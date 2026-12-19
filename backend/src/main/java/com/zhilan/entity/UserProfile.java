package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class UserProfile {
    private Long id;
    private Long userId;
    private String major;
    private String foundation;
    private String goal;
    private String learningStyle;
    private String weakPoints;
    private String strengths;
    private Integer dailyMinutes;
    private String courseFocus;
    private Integer version;
    private LocalDateTime updatedAt;
}