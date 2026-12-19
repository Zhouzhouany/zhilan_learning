package com.zhilan.controller;

import com.zhilan.common.PageResult;
import com.zhilan.common.Result;
import com.zhilan.dto.ResourceDtos;
import com.zhilan.entity.AiGenerationTask;
import com.zhilan.service.ResourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {
    private final ResourceService resourceService;

    @GetMapping
    public Result<PageResult<Map<String, Object>>> list(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "20") int size,
                                                        @RequestParam(required = false) String type,
                                                        @RequestParam(required = false) String keyword) {
        return Result.ok(resourceService.list(type, keyword, page, size));
    }

    @PostMapping("/generate")
    public Result<ResourceDtos.GenerateResponse> generate(@Valid @RequestBody ResourceDtos.GenerateRequest req) {
        return Result.ok(resourceService.generate(req));
    }

    @GetMapping("/tasks/{taskId}")
    public Result<AiGenerationTask> task(@PathVariable Long taskId) {
        return Result.ok(resourceService.task(taskId));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(resourceService.detail(id));
    }

    @PostMapping("/{id}/complete")
    public Result<Map<String, Object>> complete(@PathVariable Long id, @RequestBody(required = false) ResourceDtos.CompleteRequest req) {
        return Result.ok(resourceService.complete(id, req == null ? new ResourceDtos.CompleteRequest(null, null) : req));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        resourceService.delete(id);
        return Result.ok();
    }
}