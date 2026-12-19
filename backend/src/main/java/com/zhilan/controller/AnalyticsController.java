package com.zhilan.controller;

import com.zhilan.common.Result;
import com.zhilan.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    @GetMapping("/overview")
    public Result<Map<String, Object>> overview() {
        return Result.ok(analyticsService.overview());
    }

    @GetMapping("/trends")
    public Result<List<Map<String, Object>>> trends(@RequestParam(defaultValue = "7") int days) {
        return Result.ok(analyticsService.trends(days));
    }

    @GetMapping("/reports")
    public Result<Map<String, Object>> reports() {
        return Result.ok(analyticsService.reports());
    }
}