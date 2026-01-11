package com.tts.service;

import com.tts.config.TtsProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.TimeUnit;

/**
 * 文件清理服务
 * 定期清理过期的音频文件
 */
@Slf4j
@Service
public class FileCleanupService {

    @Autowired
    private TtsProperties ttsProperties;

    /**
     * 每天凌晨2点执行清理任务
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void cleanupOldFiles() {
        log.info("开始清理过期文件...");
        
        Path outputPath = Paths.get(ttsProperties.getOutput().getDirectory());
        if (!Files.exists(outputPath)) {
            log.debug("输出目录不存在，跳过清理");
            return;
        }

        int retentionDays = ttsProperties.getOutput().getRetentionDays();
        Instant cutoffTime = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        
        int deletedCount = 0;
        long freedSpace = 0;

        try {
            File[] files = outputPath.toFile().listFiles((dir, name) -> 
                    name.toLowerCase().endsWith(".wav") || 
                    name.toLowerCase().endsWith(".mp3"));
            
            if (files == null) {
                return;
            }

            for (File file : files) {
                try {
                    FileTime fileTime = Files.getLastModifiedTime(file.toPath());
                    if (fileTime.toInstant().isBefore(cutoffTime)) {
                        long fileSize = file.length();
                        if (file.delete()) {
                            deletedCount++;
                            freedSpace += fileSize;
                            log.debug("删除过期文件: {}, 大小: {} bytes", file.getName(), fileSize);
                        } else {
                            log.warn("删除文件失败: {}", file.getAbsolutePath());
                        }
                    }
                } catch (Exception e) {
                    log.warn("处理文件时出错: {}", file.getAbsolutePath(), e);
                }
            }

            log.info("文件清理完成: 删除 {} 个文件，释放空间 {} MB", 
                    deletedCount, freedSpace / 1024 / 1024);

        } catch (Exception e) {
            log.error("清理文件时出错", e);
        }
    }
}
