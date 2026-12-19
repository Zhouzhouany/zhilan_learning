package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PlanModule {
    private Long id;
    private Long planId;
    private String title;
    private String description;
    private Integer sortOrder;
    private Integer estimatedMinutes;
    private String status;
    private Integer mastery;
    private LocalDateTime createdAt;
}