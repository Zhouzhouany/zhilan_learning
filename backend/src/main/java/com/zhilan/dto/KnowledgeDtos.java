package com.zhilan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class KnowledgeDtos {
    public record NoteRequest(
            @NotBlank(message = "请输入笔记标题") @Size(max = 200) String title,
            @NotBlank(message = "请输入笔记内容") String content,
            String tags,
            Long planId,
            Long resourceId) {
    }

    public record FlashcardRequest(
            @NotBlank(message = "请输入卡片正面问题") String front,
            @NotBlank(message = "请输入卡片背面答案") String back,
            String knowledgePoint,
            Long resourceId) {
    }

    public record FlashcardReviewRequest(@NotBlank(message = "请选择复习结果") String result) {
    }
}