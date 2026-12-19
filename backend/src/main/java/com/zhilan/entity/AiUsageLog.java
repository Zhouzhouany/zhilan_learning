package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiUsageLog {
    private Long id;
    private Long userId;
    private String scene;
    private String model;
    private Integer promptTokens;
    private Integer completionTokens;
    private Integer totalTokens;
    private Integer durationMs;
    private Integer success;
    private LocalDateTime createdAt;
}