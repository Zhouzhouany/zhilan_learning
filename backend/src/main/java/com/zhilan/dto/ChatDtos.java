package com.zhilan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChatDtos {
    public record CreateConversationRequest(@Size(max = 200) String title, Long planId) {
    }

    public record ChatRequest(
            @NotBlank(message = "请输入你的问题") @Size(max = 4000, message = "单次提问最多 4000 字") String content,
            Long planId,
            Long resourceId) {
    }
}