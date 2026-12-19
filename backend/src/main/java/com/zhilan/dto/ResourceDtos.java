package com.zhilan.dto;

import jakarta.validation.constraints.NotBlank;

public class ResourceDtos {
    public record GenerateRequest(
            @NotBlank(message = "请选择资源类型") String type,
            String title,
            @NotBlank(message = "请选择课程") String course,
            @NotBlank(message = "请输入知识点") String knowledgePoint,
            Long planId,
            Long moduleId,
            Long taskId,
            String requirement) {
    }

    public record GenerateResponse(Long taskId) {
    }

    public record CompleteRequest(Integer durationSeconds, Integer progress) {
    }
}