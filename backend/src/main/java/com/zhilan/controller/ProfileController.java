package com.zhilan.controller;

import com.zhilan.common.Result;
import com.zhilan.dto.ProfileDtos;
import com.zhilan.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final ProfileService profileService;

    @GetMapping
    public Result<ProfileDtos.ProfileVO> get() {
        return Result.ok(profileService.getMine());
    }

    @PutMapping
    public Result<ProfileDtos.ProfileVO> update(@Valid @RequestBody ProfileDtos.UpdateRequest req) {
        return Result.ok(profileService.update(req));
    }

    @PostMapping("/analyze")
    public Result<ProfileDtos.ProfileVO> analyze(@Valid @RequestBody ProfileDtos.AnalyzeRequest req) {
        return Result.ok(profileService.analyze(req));
    }

    @GetMapping("/interview")
    public Result<List<Map<String, String>>> interview() {
        return Result.ok(List.of(
                Map.of("key", "focus", "question", "这学期你主要想攻克哪一门计算机课程？", "placeholder", "例如：数据结构与算法中的树和图"),
                Map.of("key", "foundation", "question", "你目前的基础如何？哪些内容能独立完成，哪些还比较模糊？", "placeholder", "例如：会写 Java 基础代码，但递归和复杂度分析不熟"),
                Map.of("key", "goal", "question", "你希望学完后能独立做到什么？", "placeholder", "例如：能独立完成树、图与排序综合题"),
                Map.of("key", "style", "question", "你更喜欢怎样的学习材料和组织方式？", "placeholder", "例如：图示加代码对照，先理解过程再刷题"),
                Map.of("key", "time", "question", "每天大概能拿出多少分钟学习？", "placeholder", "例如：60 分钟")));
    }
}