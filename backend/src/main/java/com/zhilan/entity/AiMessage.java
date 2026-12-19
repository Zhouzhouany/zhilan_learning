package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AiMessage {
    private Long id;
    private Long conversationId;
    private String role;
    private String content;
    private String agentStage;
    private Integer tokenCount;
    private String citationsJson;
    private LocalDateTime createdAt;
}