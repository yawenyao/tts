package com.tts.dto;

import lombok.Builder;
import lombok.Data;

/**
 * 统一成功响应
 */
@Data
@Builder
public class SuccessResponse {
    private Boolean success;
    private String message;
    private Object data;
    private Long timestamp;
}
