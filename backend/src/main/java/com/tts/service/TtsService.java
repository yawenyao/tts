package com.tts.service;

import com.tts.config.TtsProperties;
import com.tts.exception.TtsException;
import com.tts.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.*;

/**
 * TTS 服务
 */
@Slf4j
@Service
public class TtsService {

    @Autowired
    private TtsProperties ttsProperties;
    
    @Autowired
    private TtsMetrics ttsMetrics;
    
    private final ExecutorService executorService = Executors.newCachedThreadPool();
    
    private String resolvedPythonScriptPath;
    private String resolvedPythonExecutable;
    
    @PostConstruct
    public void init() {
        // 解析并规范化路径
        String baseDir = System.getProperty("user.dir");
        resolvedPythonScriptPath = PathUtils.normalizePath(
                PathUtils.resolvePath(ttsProperties.getPython().getScriptPath(), baseDir));
        resolvedPythonExecutable = PathUtils.normalizePath(
                PathUtils.resolvePath(ttsProperties.getPython().getExecutable(), baseDir));
        
        log.info("Python 脚本路径: {}", resolvedPythonScriptPath);
        log.info("Python 可执行文件: {}", resolvedPythonExecutable);
    }

    /**
     * 生成语音文件
     */
    public File generateSpeech(String text, String voice) throws TtsException {
        long startTime = System.currentTimeMillis();
        ttsMetrics.recordRequest();
        
        try {
            // 验证输入
            validateInput(text);
            
            // 确保输出目录存在
            Path outputPath = Paths.get(ttsProperties.getOutput().getDirectory());
            try {
                if (!Files.exists(outputPath)) {
                    Files.createDirectories(outputPath);
                }
            } catch (IOException e) {
                log.error("创建输出目录失败: {}", outputPath, e);
                throw new TtsException("OUTPUT_DIR_ERROR", "无法创建输出目录", e);
            }

            // 生成唯一的文件名
            String fileName = UUID.randomUUID().toString() + ".wav";
            File outputFile = new File(ttsProperties.getOutput().getDirectory(), fileName);

            // 执行 Python 脚本
            ProcessResult result = executePythonScript(text, voice, outputFile);
            
            // 验证输出文件
            if (!outputFile.exists() || outputFile.length() == 0) {
                throw new TtsException("OUTPUT_FILE_ERROR", "生成的音频文件不存在或为空");
            }
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("TTS 生成成功: {}, 大小: {} bytes, 耗时: {} ms", 
                    outputFile.getAbsolutePath(), outputFile.length(), duration);
            
            ttsMetrics.recordSuccess(duration);
            return outputFile;
            
        } catch (TimeoutException e) {
            log.error("TTS 生成超时: 文本长度={}, 超时时间={}秒", 
                    text.length(), ttsProperties.getTimeoutSeconds());
            ttsMetrics.recordFailure();
            throw new TtsException("TIMEOUT_ERROR", "TTS 生成超时，请稍后重试", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("TTS 生成被中断", e);
            ttsMetrics.recordFailure();
            throw new TtsException("INTERRUPTED_ERROR", "TTS 生成被中断", e);
        } catch (TtsException e) {
            ttsMetrics.recordFailure();
            throw e;
        } catch (Exception e) {
            log.error("TTS 生成失败: 文本长度={}", text.length(), e);
            ttsMetrics.recordFailure();
            throw new TtsException("GENERATION_ERROR", "TTS 生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * 验证输入参数
     */
    private void validateInput(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new TtsException("INVALID_INPUT", "文本内容不能为空");
        }
        
        if (text.length() > ttsProperties.getMaxTextLength()) {
            throw new TtsException("TEXT_TOO_LONG", 
                    String.format("文本长度超过限制: %d > %d", 
                            text.length(), ttsProperties.getMaxTextLength()));
        }
    }

    /**
     * 执行 Python 脚本
     */
    private ProcessResult executePythonScript(String text, String voice, File outputFile) 
            throws IOException, InterruptedException, TimeoutException, ExecutionException {
        
        ProcessBuilder processBuilder = buildProcessBuilder(text, voice, outputFile);
        
        log.debug("执行 Python 命令: {}", String.join(" ", processBuilder.command()));
        
        Process process = processBuilder.start();
        
        // 使用 Future 实现超时控制
        Future<ProcessResult> future = executorService.submit(() -> {
            try {
                // 读取输出
                StringBuilder output = new StringBuilder();
                StringBuilder errorOutput = new StringBuilder();
                
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), "UTF-8"));
                     BufferedReader errorReader = new BufferedReader(
                        new InputStreamReader(process.getErrorStream(), "UTF-8"))) {
                    
                    // 读取标准输出和错误输出
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append("\n");
                    }
                    while ((line = errorReader.readLine()) != null) {
                        errorOutput.append(line).append("\n");
                    }
                }
                
                int exitCode = process.waitFor();
                
                return new ProcessResult(exitCode, output.toString(), errorOutput.toString());
            } catch (Exception e) {
                log.error("读取 Python 输出失败", e);
                process.destroyForcibly();
                throw new RuntimeException(e);
            }
        });
        
        try {
            log.info("⏳ 等待 Python 进程完成（超时时间: {} 秒）...", ttsProperties.getTimeoutSeconds());
            ProcessResult result = future.get(ttsProperties.getTimeoutSeconds(), TimeUnit.SECONDS);
            
            log.info("📊 Python 进程执行完成，退出码: {}", result.getExitCode());
            
            if (result.getExitCode() != 0) {
                log.error("❌ Python TTS 服务执行失败");
                log.error("   退出码: {}", result.getExitCode());
                log.error("   标准输出: {}", result.getOutput());
                log.error("   错误输出: {}", result.getErrorOutput());
                
                // 尝试解析错误信息
                String errorMessage = parseErrorMessage(result.getErrorOutput());
                throw new TtsException("PYTHON_EXECUTION_ERROR", errorMessage);
            }
            
            // 记录 Python 的输出（成功时）
            if (result.getOutput() != null && !result.getOutput().trim().isEmpty()) {
                log.info("📄 Python 输出: {}", result.getOutput().trim());
            }
            
            return result;
            
        } catch (TimeoutException e) {
            process.destroyForcibly();
            future.cancel(true);
            throw e;
        }
    }

    /**
     * 构建进程构建器
     */
    private ProcessBuilder buildProcessBuilder(String text, String voice, File outputFile) {
        String dockerPythonService = System.getenv("DOCKER_PYTHON_SERVICE");
        ProcessBuilder processBuilder;
        
        if (dockerPythonService != null && !dockerPythonService.isEmpty()) {
            // Docker 环境
            String containerOutputPath = "/app/output/" + outputFile.getName();
            processBuilder = new ProcessBuilder(
                    "docker", "exec", "-i", dockerPythonService,
                    resolvedPythonExecutable,
                    resolvedPythonScriptPath,
                    "--text", text,
                    "--voice", voice,
                    "--output", containerOutputPath,
                    "--engine", ttsProperties.getEngine()
            );
            log.info("🐳 Docker 环境: 将通过 docker exec 调用 Python 服务容器: {}", dockerPythonService);
        } else {
            // 本地环境
            processBuilder = new ProcessBuilder(
                    resolvedPythonExecutable,
                    resolvedPythonScriptPath,
                    "--text", text,
                    "--voice", voice,
                    "--output", outputFile.getAbsolutePath(),
                    "--engine", ttsProperties.getEngine()
            );
            log.info("💻 本地环境: 将直接调用 Python 脚本");
        }
        
        // 记录完整的命令（用于调试）
        String command = String.join(" ", processBuilder.command());
        log.info("📝 Python 命令: {}", command);
        log.info("📁 输出文件路径: {}", outputFile.getAbsolutePath());
        
        processBuilder.redirectErrorStream(false);
        return processBuilder;
    }

    /**
     * 解析错误信息
     */
    private String parseErrorMessage(String errorOutput) {
        if (errorOutput == null || errorOutput.trim().isEmpty()) {
            return "Python 服务执行失败";
        }
        
        // 尝试解析 JSON 错误响应
        try {
            if (errorOutput.contains("\"status\":\"error\"")) {
                // 提取错误消息
                int messageIndex = errorOutput.indexOf("\"message\":");
                if (messageIndex > 0) {
                    int start = errorOutput.indexOf("\"", messageIndex + 10) + 1;
                    int end = errorOutput.indexOf("\"", start);
                    if (end > start) {
                        return errorOutput.substring(start, end);
                    }
                }
            }
        } catch (Exception e) {
            log.debug("解析错误信息失败", e);
        }
        
        return errorOutput.length() > 200 ? errorOutput.substring(0, 200) + "..." : errorOutput;
    }

    /**
     * 进程执行结果
     */
    @lombok.Data
    private static class ProcessResult {
        private final int exitCode;
        private final String output;
        private final String errorOutput;
    }
}
