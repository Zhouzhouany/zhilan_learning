package com.zhilan.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.common.BizException;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
@ConditionalOnProperty(name = "ai.mock-enabled", havingValue = "false", matchIfMissing = true)
public class DeepSeekAiClient implements AiClient {
    private static final MediaType JSON = MediaType.Companion.parse("application/json; charset=utf-8");

    private final ObjectMapper objectMapper;
    private final OkHttpClient httpClient;
    private final String baseUrl;
    private final String apiKey;
    private final String model;

    public DeepSeekAiClient(ObjectMapper objectMapper,
                            @Value("${ai.deepseek.base-url}") String baseUrl,
                            @Value("${ai.deepseek.api-key:}") String apiKey,
                            @Value("${ai.deepseek.model}") String model) {
        this.objectMapper = objectMapper;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.httpClient = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(15))
                .readTimeout(Duration.ofSeconds(120))
                .writeTimeout(Duration.ofSeconds(30))
                .build();
    }

    @Override
    public AiResult chat(String scene, String system, String user, boolean jsonMode) {
        ensureKey();
        Map<String, Object> payload = basePayload(system, user, false, jsonMode);
        String body = writeJson(payload);
        IOException last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                Request request = new Request.Builder().url(baseUrl + "/chat/completions")
                        .header("Authorization", "Bearer " + apiKey)
                        .header("Content-Type", "application/json")
                        .post(RequestBody.Companion.create(body, JSON)).build();
                try (Response response = httpClient.newCall(request).execute()) {
                    String text = response.body() == null ? "" : response.body().string();
                    if (!response.isSuccessful()) {
                        if (response.code() == 401 || response.code() == 403) {
                            throw new BizException(502, "DeepSeek API Key 无效或无权限（HTTP " + response.code() + "），请更换有效的 DEEPSEEK_API_KEY，或设置 AI_MOCK_ENABLED=true 使用本地演示模式");
                        }
                        if (response.code() == 402) {
                            throw new BizException(502, "DeepSeek 账户余额不足（HTTP 402），请充值或设置 AI_MOCK_ENABLED=true 使用本地演示模式");
                        }
                        if (response.code() == 429 || response.code() >= 500) {
                            last = new IOException("DeepSeek HTTP " + response.code());
                            sleep(attempt);
                            continue;
                        }
                        throw new BizException(502, "DeepSeek 调用失败：" + extractError(text, response.code()));
                    }
                    JsonNode root = objectMapper.readTree(text);
                    String content = root.path("choices").path(0).path("message").path("content").asText("");
                    int prompt = root.path("usage").path("prompt_tokens").asInt(estimateTokens(system + user));
                    int completion = root.path("usage").path("completion_tokens").asInt(estimateTokens(content));
                    return new AiResult(content, prompt, completion);
                }
            } catch (IOException e) {
                last = e;
                sleep(attempt);
            }
        }
        throw new BizException(503, "DeepSeek 暂时无法连接：" + (last == null ? "未知错误" : last.getMessage()));
    }

    @Override
    public AiResult stream(String scene, String system, String user, Consumer<String> onDelta) {
        ensureKey();
        Map<String, Object> payload = basePayload(system, user, true, false);
        String body = writeJson(payload);
        Request request = new Request.Builder().url(baseUrl + "/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .post(RequestBody.Companion.create(body, JSON)).build();
        StringBuilder all = new StringBuilder();
        int promptTokens = estimateTokens(system + user);
        int completionTokens = 0;
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                if (response.code() == 401 || response.code() == 403) {
                    throw new BizException(502, "DeepSeek API Key 无效或无权限（HTTP " + response.code() + "），请更换有效的 DEEPSEEK_API_KEY，或设置 AI_MOCK_ENABLED=true 使用本地演示模式");
                }
                if (response.code() == 402) {
                    throw new BizException(502, "DeepSeek 账户余额不足（HTTP 402），请充值或设置 AI_MOCK_ENABLED=true 使用本地演示模式");
                }
                String text = response.body() == null ? "" : response.body().string();
                throw new BizException(502, "DeepSeek 调用失败：" + extractError(text, response.code()));
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body().byteStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if (data.isEmpty() || "[DONE]".equals(data)) {
                        continue;
                    }
                    JsonNode node = objectMapper.readTree(data);
                    JsonNode usage = node.path("usage");
                    if (usage.isObject()) {
                        promptTokens = usage.path("prompt_tokens").asInt(promptTokens);
                        completionTokens = usage.path("completion_tokens").asInt(completionTokens);
                    }
                    String delta = node.path("choices").path(0).path("delta").path("content").asText("");
                    if (!delta.isEmpty()) {
                        all.append(delta);
                        onDelta.accept(delta);
                    }
                }
            }
        } catch (IOException e) {
            throw new BizException(503, "DeepSeek 流式连接中断：" + e.getMessage());
        }
        if (completionTokens == 0) {
            completionTokens = estimateTokens(all.toString());
        }
        return new AiResult(all.toString(), promptTokens, completionTokens);
    }

    private Map<String, Object> basePayload(String system, String user, boolean stream, boolean jsonMode) {
        List<Map<String, String>> messages = new ArrayList<>();
        if (system != null && !system.isBlank()) {
            messages.add(Map.of("role", "system", "content", system));
        }
        messages.add(Map.of("role", "user", "content", user == null ? "" : user));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("messages", messages);
        payload.put("stream", stream);
        payload.put("temperature", jsonMode ? 0.3 : 0.7);
        if (jsonMode) {
            payload.put("response_format", Map.of("type", "json_object"));
        }
        return payload;
    }

    private void ensureKey() {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BizException(503, "尚未配置 DeepSeek API Key，请在后端本地配置或环境变量中设置 DEEPSEEK_API_KEY");
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (IOException e) {
            throw new BizException(500, "构造 AI 请求失败");
        }
    }

    private String extractError(String body, int code) {
        try {
            JsonNode node = objectMapper.readTree(body);
            String message = node.path("error").path("message").asText("");
            if (!message.isBlank()) {
                return "HTTP " + code + "，" + message;
            }
        } catch (Exception ignored) {
        }
        return "HTTP " + code;
    }

    private int estimateTokens(String text) {
        if (text == null) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(text.length() / 2.0));
    }

    private void sleep(int attempt) {
        try {
            Thread.sleep(600L * (attempt + 1));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}