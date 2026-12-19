package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class Note {
    private Long id;
    private Long userId;
    private Long planId;
    private Long resourceId;
    private String title;
    private String content;
    private String tags;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}