package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class PlanTask {
    private Long id;
    private Long moduleId;
    private String title;
    private String type;
    private String status;
    private LocalDate dueDate;
    private Long resourceId;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}