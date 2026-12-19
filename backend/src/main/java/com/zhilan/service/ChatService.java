package com.zhilan.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.ai.AiClient;
import com.zhilan.common.BizException;
import com.zhilan.dto.ChatDtos;
import com.zhilan.dto.ProfileDtos;
import com.zhilan.entity.*;
import com.zhilan.mapper.ChatMapper;
import com.zhilan.mapper.PlanMapper;
import com.zhilan.mapper.ResourceMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.Executor;

@Service
@RequiredArgsConstructor
public class ChatService {
    private static final String TUTOR_SYSTEM = "你是知澜智学的计算机课程学习助手。回答要准确、具体、循序渐进，优先结合学生的画像、当前计划和知识库片段。涉及代码时给出关键代码与边界条件。若使用了知识库片段，请在回答末尾用 [1] [2] 标注来源编号；没有提供知识库片段时不要编造引用。不要写空泛的鼓励语。";

    private final ChatMapper chatMapper;
    private final PlanMapper planMapper;
    private final ResourceMapper resourceMapper;
    private final ProfileService profileService;
    private final KbService kbService;
    private final AiClient aiClient;
    private final AiUsageService usageService;
    private final ObjectMapper objectMapper;
    private final LogService logService;
    private final Executor aiExecutor;

    @Value("${ai.daily-token-limit:80000}")
    private long dailyTokenLimit;

    public List<AiConversation> listConversations() {
        return chatMapper.listConversations(SecurityUtils.userId());
    }

    public AiConversation createConversation(ChatDtos.CreateConversationRequest req) {
        Long userId = SecurityUtils.userId();
        AiConversation conv = new AiConversation();
        conv.setUserId(userId);
        conv.setPlanId(req != null ? req.planId() : null);
        conv.setTitle(req != null && req.title() != null && !req.title().isBlank() ? req.title().trim() : "新对话");
        chatMapper.insertConversation(conv);
        return chatMapper.findConversation(conv.getId());
    }

    public List<AiMessage> listMessages(Long conversationId) {
        requireOwned(SecurityUtils.userId(), conversationId);
        return chatMapper.listMessages(conversationId);
    }

    public void deleteConversation(Long conversationId) {
        requireOwned(SecurityUtils.userId(), conversationId);
        chatMapper.deleteConversation(conversationId);
    }

    public SseEmitter stream(Long conversationId, ChatDtos.ChatRequest req) {
        Long userId = SecurityUtils.userId();
        AiConversation conv = requireOwned(userId, conversationId);
        if (chatMapper.sumTokensToday(userId) >= dailyTokenLimit) {
            throw new BizException(429, "今日 AI Token 额度已用完，明天会自动恢复");
        }
        String content = req.content().trim();
        List<AiMessage> history = chatMapper.listMessages(conversationId);
        AiMessage userMsg = new AiMessage();
        userMsg.setConversationId(conversationId);
        userMsg.setRole("user");
        userMsg.setContent(content);
        userMsg.setTokenCount(0);
        chatMapper.insertMessage(userMsg);
        if (history.isEmpty() && ("新对话".equals(conv.getTitle()) || conv.getTitle() == null || conv.getTitle().isBlank())) {
            chatMapper.updateConversationTitle(conversationId, content.substring(0, Math.min(content.length(), 24)));
        } else {
            chatMapper.touchConversation(conversationId);
        }

        Long planId = req.planId() != null ? req.planId() : conv.getPlanId();
        SseEmitter emitter = new SseEmitter(180_000L);
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> {
        });
        aiExecutor.execute(() -> runStream(emitter, userId, conversationId, planId, req.resourceId(), content));
        return emitter;
    }

    private void runStream(SseEmitter emitter, Long userId, Long conversationId, Long planId, Long resourceId, String content) {
        long start = System.currentTimeMillis();
        try {
            send(emitter, "stage", Map.of("code", "retrieving", "label", "检索课程知识库与学习上下文", "status", "running"));
            List<Map<String, Object>> hits;
            try {
                hits = kbService.search(content, 5);
            } catch (Exception e) {
                hits = List.of();
            }
            StringBuilder context = new StringBuilder();
            List<Map<String, Object>> citations = new ArrayList<>();
            int idx = 1;
            for (Map<String, Object> hit : hits) {
                context.append("[").append(idx).append("] 来源：").append(hit.get("documentTitle"))
                        .append("｜片段：").append(hit.get("content")).append("\n");
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("index", idx);
                c.put("chunkId", hit.get("chunkId"));
                c.put("documentId", hit.get("documentId"));
                c.put("documentTitle", hit.get("documentTitle"));
                citations.add(c);
                idx++;
            }

            ProfileDtos.ProfileVO profile = profileService.get(userId);
            StringBuilder userPrompt = new StringBuilder();
            userPrompt.append("学生画像：课程方向 ").append(safe(profile.courseFocus()))
                    .append("；目标 ").append(safe(profile.goal()))
                    .append("；薄弱点 ").append(profile.weakPoints())
                    .append("；偏好 ").append(safe(profile.learningStyle())).append("\n");
            if (planId != null) {
                StudyPlan plan = planMapper.findById(planId);
                if (plan != null && plan.getUserId().equals(userId)) {
                    userPrompt.append("当前学习计划：").append(plan.getTitle()).append("（").append(plan.getSubject())
                            .append("，进度 ").append(plan.getProgress()).append("%）\n");
                }
            }
            if (resourceId != null) {
                LearningResource r = resourceMapper.findById(resourceId);
                if (r != null && r.getUserId().equals(userId)) {
                    userPrompt.append("当前学习资源：").append(r.getTitle()).append("（").append(r.getCourse())
                            .append(" · ").append(r.getKnowledgePoint()).append("）摘要：").append(safe(r.getSummary())).append("\n");
                }
            }
            if (!context.isEmpty()) {
                userPrompt.append("知识库片段：\n").append(context);
            } else {
                userPrompt.append("知识库片段：没有检索到相关片段，请基于计算机课程通用知识回答，并避免伪造引用。\n");
            }
            userPrompt.append("学生问题：").append(content);

            send(emitter, "stage", Map.of("code", "generating", "label", "组织回答", "status", "running"));
            StringBuilder full = new StringBuilder();
            AiClient.AiResult result;
            try {
                result = aiClient.stream("tutor", TUTOR_SYSTEM, userPrompt.toString(), delta -> {
                    full.append(delta);
                    send(emitter, "delta", Map.of("text", delta));
                });
                usageService.record(userId, "chat", result, start, true);
            } catch (RuntimeException e) {
                usageService.record(userId, "chat", null, start, false);
                throw e;
            }

            String answer = full.length() > 0 ? full.toString() : result.content();
            AiMessage assistant = new AiMessage();
            assistant.setConversationId(conversationId);
            assistant.setRole("assistant");
            assistant.setContent(answer);
            assistant.setAgentStage("tutor");
            assistant.setTokenCount(result.totalTokens());
            assistant.setCitationsJson(citations.isEmpty() ? null : objectMapper.writeValueAsString(citations));
            chatMapper.insertMessage(assistant);
            chatMapper.touchConversation(conversationId);
            logService.log(userId, "CHAT", "ASK", content.substring(0, Math.min(content.length(), 80)));

            Map<String, Object> done = new LinkedHashMap<>();
            done.put("messageId", assistant.getId());
            done.put("conversationId", conversationId);
            done.put("citations", citations);
            done.put("usage", Map.of("promptTokens", result.promptTokens(), "completionTokens", result.completionTokens(),
                    "totalTokens", result.totalTokens()));
            send(emitter, "done", done);
            emitter.complete();
        } catch (Exception e) {
            String message = e.getMessage() == null ? "回答生成失败，请重试" : e.getMessage();
            send(emitter, "error", Map.of("message", message));
            emitter.complete();
        }
    }

    private void send(SseEmitter emitter, String event, Object data) {
        try {
            String json = objectMapper.writeValueAsString(data);
            emitter.send(SseEmitter.event().name(event).data(json, MediaType.TEXT_PLAIN));
        } catch (IOException | IllegalStateException ignored) {
            // 客户端已断开时不再继续发送
        }
    }

    private AiConversation requireOwned(Long userId, Long id) {
        AiConversation conv = chatMapper.findConversation(id);
        if (conv == null || !conv.getUserId().equals(userId)) {
            throw new BizException(404, "对话不存在");
        }
        return conv;
    }

    private String safe(String value) {
        return value == null || value.isBlank() ? "未填写" : value;
    }
}