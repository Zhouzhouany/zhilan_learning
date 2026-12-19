package com.zhilan.service;

import com.zhilan.ai.AiClient;
import com.zhilan.entity.AiUsageLog;
import com.zhilan.mapper.ChatMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AiUsageService {
    private final ChatMapper chatMapper;

    @Value("${ai.deepseek.model}")
    private String model;

    public void record(Long userId, String scene, AiClient.AiResult result, long startMs, boolean success) {
        AiUsageLog log = new AiUsageLog();
        log.setUserId(userId);
        log.setScene(scene);
        log.setModel(model);
        int prompt = result == null ? 0 : result.promptTokens();
        int completion = result == null ? 0 : result.completionTokens();
        log.setPromptTokens(prompt);
        log.setCompletionTokens(completion);
        log.setTotalTokens(prompt + completion);
        log.setDurationMs((int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - startMs));
        log.setSuccess(success ? 1 : 0);
        chatMapper.insertUsage(log);
    }
}