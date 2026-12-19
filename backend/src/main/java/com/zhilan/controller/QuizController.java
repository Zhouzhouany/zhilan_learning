package com.zhilan.controller;

import com.zhilan.common.Result;
import com.zhilan.dto.QuizDtos;
import com.zhilan.service.QuizService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class QuizController {
    private final QuizService quizService;

    @PostMapping("/quizzes/{resourceId}/submit")
    public Result<Map<String, Object>> submit(@PathVariable Long resourceId, @Valid @RequestBody QuizDtos.SubmitRequest req) {
        return Result.ok(quizService.submit(resourceId, req));
    }

    @GetMapping("/wrong-questions")
    public Result<List<Map<String, Object>>> wrongList(@RequestParam(required = false) Integer mastered) {
        return Result.ok(quizService.listWrong(mastered));
    }

    @PostMapping("/wrong-questions/{id}/review")
    public Result<Map<String, Object>> review(@PathVariable Long id, @RequestBody QuizDtos.ReviewRequest req) {
        return Result.ok(quizService.reviewWrong(id, req));
    }

    @PostMapping("/wrong-questions/{id}/explain")
    public Result<Map<String, String>> explain(@PathVariable Long id) {
        return Result.ok(Map.of("explanation", quizService.explainWrong(id)));
    }
}