package com.tts.controller;

import com.tts.dto.TtsRequest;
import com.tts.dto.SuccessResponse;
import com.tts.exception.TtsException;
import com.tts.service.TtsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.io.File;

/**
 * TTS 控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/tts")
@CrossOrigin(origins = "*")
public class TtsController {

    @Autowired
    private TtsService ttsService;

    /**
     * 生成语音
     */
    @PostMapping("/generate")
    public ResponseEntity<?> generateSpeech(@Valid @RequestBody TtsRequest request) {
        String requestId = java.util.UUID.randomUUID().toString();
        log.info("[{}] 收到 TTS 请求: textLength={}, voice={}", 
                requestId, request.getText().length(), request.getVoice());
        
        try {
            File audioFile = ttsService.generateSpeech(request.getText(), request.getVoice());
            
            Resource resource = new FileSystemResource(audioFile);
            
            log.info("[{}] TTS 生成成功: file={}, size={} bytes", 
                    requestId, audioFile.getName(), audioFile.length());
            
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename=\"" + audioFile.getName() + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(audioFile.length())
                    .body(resource);
                    
        } catch (TtsException e) {
            log.warn("[{}] TTS 业务异常: [{}] {}", requestId, e.getErrorCode(), e.getMessage());
            throw e; // 由全局异常处理器处理
        } catch (Exception e) {
            log.error("[{}] TTS 生成失败", requestId, e);
            throw new com.tts.exception.TtsException("UNKNOWN_ERROR", "TTS 生成失败", e);
        }
    }

}
