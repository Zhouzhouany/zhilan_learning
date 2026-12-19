package com.zhilan.dto;

import jakarta.validation.constraints.NotBlank;

public class KbDtos {
    public record SearchRequest(@NotBlank(message = "请输入检索问题") String query, Integer topK) {
    }
}