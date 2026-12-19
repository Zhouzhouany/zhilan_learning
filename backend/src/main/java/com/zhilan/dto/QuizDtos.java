package com.zhilan.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class QuizDtos {
    public record AnswerItem(Long questionId, String answer) {
    }

    public record SubmitRequest(@NotEmpty(message = "请先完成题目") List<AnswerItem> answers) {
    }

    public record ReviewRequest(Boolean mastered) {
    }
}