package com.zhilan.controller;

import com.zhilan.common.Result;
import com.zhilan.dto.PlanDtos;
import com.zhilan.entity.StudyPlan;
import com.zhilan.service.PlanService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/plans")
@RequiredArgsConstructor
public class PlanController {
    private final PlanService planService;

    @GetMapping
    public Result<List<StudyPlan>> list() {
        return Result.ok(planService.listMine());
    }

    @PostMapping("/draft")
    public Result<PlanDtos.DraftResponse> draft(@Valid @RequestBody PlanDtos.DraftRequest req) {
        return Result.ok(planService.draft(req));
    }

    @PostMapping
    public Result<Map<String, Object>> create(@Valid @RequestBody PlanDtos.CreateRequest req) {
        return Result.ok(planService.create(req));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(planService.detail(id));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        planService.delete(id);
        return Result.ok();
    }

    @PatchMapping("/tasks/{taskId}")
    public Result<Map<String, Object>> updateTask(@PathVariable Long taskId, @Valid @RequestBody PlanDtos.TaskUpdateRequest req) {
        return Result.ok(planService.updateTask(taskId, req));
    }
}