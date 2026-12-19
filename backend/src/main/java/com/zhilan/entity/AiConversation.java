package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiConversation {
    private Long id;
    private Long userId;
    private Long planId;
    private String title;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}