package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class LearningResource {
    private Long id;
    private Long userId;
    private Long planId;
    private Long moduleId;
    private String type;
    private String title;
    private String summary;
    private String course;
    private String knowledgePoint;
    private String contentMd;
    private String contentJson;
    private String status;
    private Long taskId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}