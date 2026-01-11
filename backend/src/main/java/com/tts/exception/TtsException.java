package com.tts.exception;

/**
 * TTS 服务自定义异常
 */
public class TtsException extends RuntimeException {
    
    private final String errorCode;
    
    public TtsException(String message) {
        super(message);
        this.errorCode = "TTS_ERROR";
    }
    
    public TtsException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public TtsException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
}
