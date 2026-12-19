package com.zhilan.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Flashcard {
    private Long id;
    private Long userId;
    private Long resourceId;
    private String front;
    private String back;
    private String knowledgePoint;
    private BigDecimal ease;
    private Integer reviewCount;
    private LocalDateTime nextReviewAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}