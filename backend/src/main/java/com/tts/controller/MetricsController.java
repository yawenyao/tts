package com.tts.controller;

import com.tts.dto.SuccessResponse;
import com.tts.service.TtsMetrics;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 指标控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/tts/metrics")
public class MetricsController {

    @Autowired
    private TtsMetrics ttsMetrics;

    @GetMapping
    public ResponseEntity<SuccessResponse> getMetrics() {
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalRequests", ttsMetrics.getTotalRequests().get());
        metrics.put("successRequests", ttsMetrics.getSuccessRequests().get());
        metrics.put("failedRequests", ttsMetrics.getFailedRequests().get());
        metrics.put("successRate", String.format("%.2f%%", ttsMetrics.getSuccessRate()));
        metrics.put("averageProcessingTime", 
                String.format("%.2f ms", ttsMetrics.getAverageProcessingTime()));

        return ResponseEntity.ok(SuccessResponse.builder()
                .success(true)
                .message("TTS Service Metrics")
                .data(metrics)
                .timestamp(System.currentTimeMillis())
                .build());
    }
}
