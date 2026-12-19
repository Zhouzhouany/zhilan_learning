package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class StudyPlan {
    private Long id;
    private Long userId;
    private String title;
    private String subject;
    private String goal;
    private LocalDate deadline;
    private Integer dailyMinutes;
    private String status;
    private Integer progress;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}