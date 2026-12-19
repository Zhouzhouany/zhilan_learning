package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class StudyRecord {
    private Long id;
    private Long userId;
    private Long resourceId;
    private Long planId;
    private String action;
    private Integer durationSeconds;
    private Integer score;
    private LocalDateTime createdAt;
}