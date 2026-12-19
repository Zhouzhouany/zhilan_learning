package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ResourceProgress {
    private Long id;
    private Long userId;
    private Long resourceId;
    private Integer progress;
    private Integer durationSeconds;
    private Integer completed;
    private LocalDateTime lastViewedAt;
}