package com.tts.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class TtsRequest {
    
    @NotBlank(message = "文本内容不能为空")
    @Size(max = 5000, message = "文本长度不能超过5000字符")
    private String text;
    
    private String voice = "default";
    
    private String speed = "1.0";
    
    private String pitch = "1.0";
}
