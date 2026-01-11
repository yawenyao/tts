package com.tts.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

/**
 * 统一错误响应
 */
@Data
@Builder
public class ErrorResponse {
    private Boolean success;
    private String errorCode;
    private String message;
    private Map<String, String> errors;
    private Long timestamp;
}
