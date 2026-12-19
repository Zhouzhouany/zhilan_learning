package com.zhilan.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class PlanDtos {
    public record DraftRequest(
            @NotBlank(message = "请输入课程方向") String subject,
            @NotBlank(message = "请输入学习目标") String goal,
            String deadline,
            Integer dailyMinutes,
            String title) {
    }

    public record TaskDraft(String title, String type) {
    }

    public record ModuleDraft(String title, String description, Integer estimatedMinutes,
                              List<TaskDraft> tasks) {
    }

    public record DraftResponse(String title, String subject, String goal, String deadline,
                                Integer dailyMinutes, List<ModuleDraft> modules) {
    }

    public record CreateRequest(
            @NotBlank(message = "请输入计划名称") @Size(max = 200) String title,
            @NotBlank(message = "请输入课程方向") String subject,
            String goal,
            String deadline,
            Integer dailyMinutes,
            @NotEmpty(message = "至少需要一个学习模块") @Valid List<ModuleDraft> modules) {
    }

    public record TaskUpdateRequest(@NotBlank(message = "请指定任务状态") String status, Long resourceId) {
    }
}