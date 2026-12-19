package com.zhilan.entity;

import lombok.Data;

@Data
public class QuizQuestion {
    private Long id;
    private Long resourceId;
    private String type;
    private String stem;
    private String optionsJson;
    private String answer;
    private String analysis;
    private String difficulty;
    private String knowledgePoint;
    private Integer sortOrder;
}