package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WrongQuestion {
    private Long id;
    private Long userId;
    private Long questionId;
    private String wrongAnswer;
    private Integer reviewCount;
    private Integer mastered;
    private LocalDateTime lastReviewAt;
    private LocalDateTime createdAt;
    // joined fields
    private String stem;
    private String optionsJson;
    private String answer;
    private String analysis;
    private String type;
    private String difficulty;
    private String knowledgePoint;
    private Long resourceId;
}