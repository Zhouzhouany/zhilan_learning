package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiGenerationTask {
    private Long id;
    private Long userId;
    private String resourceType;
    private String course;
    private String knowledgePoint;
    private String prompt;
    private String status;
    private Integer progress;
    private String stage;
    private Long resultResourceId;
    private String errorMessage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}