package com.tts.service;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * TTS 服务指标统计
 */
@Slf4j
@Component
public class TtsMetrics {

    @Getter
    private final AtomicLong totalRequests = new AtomicLong(0);
    
    @Getter
    private final AtomicLong successRequests = new AtomicLong(0);
    
    @Getter
    private final AtomicLong failedRequests = new AtomicLong(0);
    
    @Getter
    private final AtomicLong totalProcessingTime = new AtomicLong(0);

    public void recordRequest() {
        totalRequests.incrementAndGet();
    }

    public void recordSuccess(long processingTimeMs) {
        successRequests.incrementAndGet();
        totalProcessingTime.addAndGet(processingTimeMs);
    }

    public void recordFailure() {
        failedRequests.incrementAndGet();
    }

    public double getAverageProcessingTime() {
        long success = successRequests.get();
        if (success == 0) {
            return 0;
        }
        return totalProcessingTime.get() / (double) success;
    }

    public double getSuccessRate() {
        long total = totalRequests.get();
        if (total == 0) {
            return 0;
        }
        return successRequests.get() / (double) total * 100;
    }
}
