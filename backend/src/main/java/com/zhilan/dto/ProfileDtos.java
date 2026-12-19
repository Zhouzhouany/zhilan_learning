package com.zhilan.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class ProfileDtos {
    public record UpdateRequest(
            String major,
            String foundation,
            String goal,
            String learningStyle,
            List<String> weakPoints,
            List<String> strengths,
            @Min(value = 10, message = "每日学习时长至少 10 分钟")
            @Max(value = 600, message = "每日学习时长不能超过 600 分钟")
            Integer dailyMinutes,
            String courseFocus) {
    }

    public record AnalyzeRequest(@NotBlank(message = "请先回答几个学习情况问题") String content) {
    }

    public record ProfileVO(Long userId, String major, String foundation, String goal,
                            String learningStyle, List<String> weakPoints, List<String> strengths,
                            Integer dailyMinutes, String courseFocus, Integer version) {
    }
}