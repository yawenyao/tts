package com.tts.controller;

import com.tts.config.TtsProperties;
import com.tts.dto.SuccessResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 健康检查控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/tts")
public class HealthController {

    @Autowired
    private TtsProperties ttsProperties;

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public ResponseEntity<SuccessResponse> health() {
        Map<String, Object> data = new HashMap<>();
        data.put("status", "UP");
        data.put("service", "TTS Backend");
        
        return ResponseEntity.ok(SuccessResponse.builder()
                .success(true)
                .message("TTS Service is running")
                .data(data)
                .timestamp(System.currentTimeMillis())
                .build());
    }

    /**
     * 就绪检查（包含依赖检查）
     */
    @GetMapping("/ready")
    public ResponseEntity<?> ready() {
        Map<String, Object> checks = new HashMap<>();
        boolean allReady = true;

        // 检查 Python 脚本
        File scriptFile = new File(ttsProperties.getPython().getScriptPath());
        boolean scriptExists = scriptFile.exists();
        checks.put("python_script", scriptExists ? "OK" : "NOT_FOUND");
        if (!scriptExists) allReady = false;

        // 检查 Python 可执行文件
        File pythonExec = new File(ttsProperties.getPython().getExecutable());
        boolean pythonExists = pythonExec.exists() || 
                              ttsProperties.getPython().getExecutable().equals("python3");
        checks.put("python_executable", pythonExists ? "OK" : "NOT_FOUND");
        if (!pythonExists) allReady = false;

        // 检查输出目录
        File outputDir = new File(ttsProperties.getOutput().getDirectory());
        boolean outputWritable = outputDir.exists() && outputDir.canWrite();
        checks.put("output_directory", outputWritable ? "OK" : "NOT_WRITABLE");
        if (!outputWritable) allReady = false;

        if (allReady) {
            return ResponseEntity.ok(SuccessResponse.builder()
                    .success(true)
                    .message("TTS Service is ready")
                    .data(checks)
                    .timestamp(System.currentTimeMillis())
                    .build());
        } else {
            return ResponseEntity.status(503).body(SuccessResponse.builder()
                    .success(false)
                    .message("TTS Service is not ready")
                    .data(checks)
                    .timestamp(System.currentTimeMillis())
                    .build());
        }
    }
}
