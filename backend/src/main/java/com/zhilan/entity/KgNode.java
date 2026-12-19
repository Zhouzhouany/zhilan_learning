package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KgNode {
    private Long id;
    private Long userId;
    private String subject;
    private String name;
    private String description;
    private Integer mastery;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}