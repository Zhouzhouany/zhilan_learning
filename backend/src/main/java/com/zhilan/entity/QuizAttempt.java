package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class QuizAttempt {
    private Long id;
    private Long userId;
    private Long resourceId;
    private Integer score;
    private String answersJson;
    private Integer wrongCount;
    private LocalDateTime createdAt;
}