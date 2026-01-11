package com.tts.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

import javax.annotation.PostConstruct;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Min;
import java.io.File;

/**
 * TTS 配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "tts")
@Validated
public class TtsProperties {

    private Python python = new Python();
    private Output output = new Output();
    
    @NotBlank(message = "TTS 引擎不能为空")
    private String engine = "edge-tts";
    
    @Min(value = 1, message = "超时时间必须大于0")
    private Long timeoutSeconds = 300L; // 默认5分钟
    
    @Min(value = 1, message = "最大文本长度必须大于0")
    private Integer maxTextLength = 5000;
    
    @Data
    public static class Python {
        @NotBlank(message = "Python 脚本路径不能为空")
        private String scriptPath = "../python-service/tts_service.py";
        
        @NotBlank(message = "Python 可执行文件路径不能为空")
        private String executable = "../python-service/.venv/bin/python3";
    }
    
    @Data
    public static class Output {
        @NotBlank(message = "输出目录不能为空")
        private String directory = "./output";
        
        @Min(value = 1, message = "文件保留天数必须大于0")
        private Integer retentionDays = 7; // 默认保留7天
    }
    
    @PostConstruct
    public void validate() {
        // 验证 Python 脚本是否存在
        File scriptFile = new File(python.getScriptPath());
        if (!scriptFile.exists()) {
            throw new IllegalStateException("Python 脚本不存在: " + python.getScriptPath());
        }
        
        // 验证 Python 可执行文件是否存在（允许使用系统 python3）
        File pythonExec = new File(python.getExecutable());
        if (!pythonExec.exists() && !python.getExecutable().equals("python3")) {
            // 如果是相对路径，尝试解析
            String baseDir = System.getProperty("user.dir");
            File resolvedExec = new File(baseDir, python.getExecutable());
            if (!resolvedExec.exists()) {
                throw new IllegalStateException("Python 可执行文件不存在: " + python.getExecutable());
            }
        }
        
        // 确保输出目录存在
        File outputDir = new File(output.getDirectory());
        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }
    }
}
