package com.zhilan.ai;

import java.util.function.Consumer;

public interface AiClient {
    AiResult chat(String scene, String system, String user, boolean jsonMode);

    AiResult stream(String scene, String system, String user, Consumer<String> onDelta);

    record AiResult(String content, int promptTokens, int completionTokens) {
        public int totalTokens() {
            return promptTokens + completionTokens;
        }
    }
}