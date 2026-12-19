package com.zhilan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zhilan.ai.AiClient;
import com.zhilan.common.BizException;
import com.zhilan.entity.*;
import com.zhilan.mapper.ChatMapper;
import com.zhilan.mapper.KnowledgeMapper;
import com.zhilan.mapper.PlanMapper;
import com.zhilan.mapper.QuizMapper;
import com.zhilan.mapper.ResourceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ResourceGenerationService {
    private static final String GENERATOR_SYSTEM = "你是知澜智学的计算机课程资源生成器，面向计算机专业学生。内容必须准确、具体、有例子，不能写空话。只输出合法 JSON，不要 Markdown 代码块。";
    private static final String REVIEW_SYSTEM = "你是知澜智学的资源质量审查员。检查资源是否准确、结构完整、难度合适、覆盖指定知识点。只输出 JSON：{\"pass\":true,\"issues\":[],\"comment\":\"...\"}。";

    private final ChatMapper chatMapper;
    private final ResourceMapper resourceMapper;
    private final QuizMapper quizMapper;
    private final KnowledgeMapper knowledgeMapper;
    private final PlanMapper planMapper;
    private final KnowledgeService knowledgeService;
    private final AiUsageService usageService;
    private final AiClient aiClient;
    private final BilibiliService bilibiliService;
    private final ObjectMapper objectMapper;
    private final LogService logService;

    @Async("aiExecutor")
    public void run(Long taskId) {
        AiGenerationTask task = chatMapper.findGenerationTask(taskId);
        if (task == null) {
            return;
        }
        Long userId = task.getUserId();
        String type = task.getResourceType();
        try {
            JsonNode ctx = task.getPrompt() == null || task.getPrompt().isBlank()
                    ? objectMapper.createObjectNode() : objectMapper.readTree(task.getPrompt());
            String title = ctx.path("title").asText("");
            String course = task.getCourse() == null ? "数据结构与算法" : task.getCourse();
            String kp = task.getKnowledgePoint() == null ? "课程核心知识点" : task.getKnowledgePoint();
            String requirement = ctx.path("requirement").asText("");
            Long planId = ctx.path("planId").isNull() ? null : ctx.path("planId").asLong(0);
            if (planId != null && planId == 0) planId = null;
            Long moduleId = ctx.path("moduleId").isNull() ? null : ctx.path("moduleId").asLong(0);
            if (moduleId != null && moduleId == 0) moduleId = null;
            Long planTaskId = ctx.path("taskId").isNull() ? null : ctx.path("taskId").asLong(0);
            if (planTaskId != null && planTaskId == 0) planTaskId = null;

            JsonNode root;
            if ("VIDEO_COURSE".equals(type)) {
                updateTask(taskId, "RUNNING", 30, "检索 B 站视频课程");
                Map<String, Object> found = bilibiliService.searchCourse(course, kp);
                Object videosObj = found.get("videos");
                ObjectNode videoRoot = objectMapper.createObjectNode();
                int count = videosObj instanceof List<?> list ? list.size() : 0;
                videoRoot.put("title", kp + " 视频课程");
                videoRoot.put("summary", "来自 B 站的「" + course + " · " + kp + "」相关视频课程，共精选 " + count + " 个，可直接在页内播放。");
                videoRoot.put("source", "BILIBILI");
                videoRoot.put("query", String.valueOf(found.get("query")));
                videoRoot.set("videos", objectMapper.valueToTree(videosObj));
                root = videoRoot;
                updateTask(taskId, "RUNNING", 78, "整理视频课程");
            } else {
                updateTask(taskId, "RUNNING", 15, "组织课程上下文");
                String prompt = "资源类型：" + type + "\n课程：" + course + "\n知识点：" + kp
                        + "\n学习要求：" + (requirement == null || requirement.isBlank() ? "结合计算机专业本科水平，给出清晰示例与易错点。" : requirement)
                        + "\n请严格按以下 JSON 结构输出：\n" + schemaFor(type);
                updateTask(taskId, "RUNNING", 35, "生成学习内容");
                long start = System.currentTimeMillis();
                AiClient.AiResult draft;
                try {
                    draft = aiClient.chat("resource:" + type, GENERATOR_SYSTEM, prompt, true);
                    usageService.record(userId, "resource:" + type, draft, start, true);
                } catch (RuntimeException e) {
                    usageService.record(userId, "resource:" + type, null, start, false);
                    throw e;
                }
                root = objectMapper.readTree(stripFence(draft.content()));
                updateTask(taskId, "RUNNING", 65, "质量审查");
                long reviewStart = System.currentTimeMillis();
                try {
                    String reviewPrompt = "资源类型：" + type + "\n知识点：" + kp + "\n资源内容：\n"
                            + trim(objectMapper.writeValueAsString(root), 5000);
                    AiClient.AiResult review = aiClient.chat("reviewer", REVIEW_SYSTEM, reviewPrompt, true);
                    usageService.record(userId, "reviewer", review, reviewStart, true);
                    JsonNode reviewNode = objectMapper.readTree(stripFence(review.content()));
                    if (!reviewNode.path("pass").asBoolean(true)) {
                        String issues = reviewNode.path("issues").toString();
                        updateTask(taskId, "RUNNING", 70, "按审查意见返修");
                        long fixStart = System.currentTimeMillis();
                        AiClient.AiResult fixed = aiClient.chat("resource:" + type, GENERATOR_SYSTEM,
                                prompt + "\n上一次审查发现的问题：" + issues + "\n请修正后重新输出完整 JSON。", true);
                        usageService.record(userId, "resource:" + type + ":revise", fixed, fixStart, true);
                        root = objectMapper.readTree(stripFence(fixed.content()));
                    }
                } catch (BizException e) {
                    if (e.getCode() == 503) throw e;
                    // 审查结果格式异常时不阻断已生成的资源
                } catch (Exception ignored) {
                    // 审查异常不阻断已生成的资源
                }
            }
            updateTask(taskId, "RUNNING", 82, "保存学习资源");
            LearningResource resource = saveResource(userId, type, root, title, course, kp, planId, moduleId);
            if (planTaskId != null) {
                linkPlanTask(userId, planTaskId, resource);
            }
            updateTask(taskId, "RUNNING", 92, "更新知识图谱");
            String graphText = resource.getContentMd() != null && !resource.getContentMd().isBlank()
                    ? resource.getContentMd() : resource.getContentJson();
            knowledgeService.updateGraphFromResource(userId, course, kp, resource.getTitle(), graphText);
            updateTask(taskId, "DONE", 100, "完成");
            AiGenerationTask done = new AiGenerationTask();
            done.setId(taskId);
            done.setResultResourceId(resource.getId());
            chatMapper.updateGenerationTask(done);
            logService.log(userId, "AI", "GENERATE", "生成资源：" + resource.getTitle());
        } catch (Exception e) {
            String message = e.getMessage() == null ? "生成失败，请重试" : e.getMessage();
            updateTask(taskId, "FAILED", 100, "生成失败");
            AiGenerationTask failed = new AiGenerationTask();
            failed.setId(taskId);
            failed.setErrorMessage(message.length() > 450 ? message.substring(0, 450) : message);
            chatMapper.updateGenerationTask(failed);
            logService.log(userId, "AI", "GENERATE_FAILED", "资源生成失败：" + message);
        }
    }

    private LearningResource saveResource(Long userId, String type, JsonNode root, String requestedTitle,
                                          String course, String kp, Long planId, Long moduleId) throws Exception {
        String title = root.path("title").asText("").trim();
        if (title.isBlank()) {
            title = requestedTitle == null || requestedTitle.isBlank() ? kp + suffix(type) : requestedTitle;
        }
        String summary = root.path("summary").asText("").trim();
        if (summary.isBlank()) {
            summary = course + " · " + kp + " 的" + typeLabel(type) + "资源";
        }
        LearningResource resource = new LearningResource();
        resource.setUserId(userId);
        resource.setPlanId(planId);
        resource.setModuleId(moduleId);
        resource.setType(type);
        resource.setTitle(title.length() > 190 ? title.substring(0, 190) : title);
        resource.setSummary(summary.length() > 490 ? summary.substring(0, 490) : summary);
        resource.setCourse(course);
        resource.setKnowledgePoint(kp);
        resource.setContentMd("ARTICLE".equals(type) ? root.path("contentMd").asText("") : null);
        if ("ARTICLE".equals(type) && (resource.getContentMd() == null || resource.getContentMd().isBlank())) {
            throw new BizException(502, "生成结果缺少讲义正文");
        }
        if ("VIDEO_COURSE".equals(type) && root.path("videos").size() == 0) {
            throw new BizException(502, "未获取到可用的 B 站视频课程");
        }
        resource.setContentJson(objectMapper.writeValueAsString(root));
        resource.setStatus("READY");
        resourceMapper.insert(resource);

        if ("QUIZ".equals(type)) {
            int order = 1;
            for (JsonNode q : root.path("questions")) {
                String stem = q.path("stem").asText("").trim();
                if (stem.isBlank()) continue;
                QuizQuestion question = new QuizQuestion();
                question.setResourceId(resource.getId());
                String qType = q.path("type").asText("SINGLE").toUpperCase();
                if (!List.of("SINGLE", "TRUE_FALSE", "SHORT").contains(qType)) qType = "SINGLE";
                question.setType(qType);
                question.setStem(stem);
                JsonNode options = q.path("options");
                question.setOptionsJson(options.isArray() ? objectMapper.writeValueAsString(options) : options.asText("[]"));
                String answer = q.path("answer").asText("").trim();
                question.setAnswer(answer.isBlank() ? "" : answer);
                question.setAnalysis(q.path("analysis").asText(""));
                String difficulty = q.path("difficulty").asText("MEDIUM").toUpperCase();
                if (!List.of("EASY", "MEDIUM", "HARD").contains(difficulty)) difficulty = "MEDIUM";
                question.setDifficulty(difficulty);
                question.setKnowledgePoint(q.path("knowledgePoint").asText(kp));
                question.setSortOrder(order++);
                quizMapper.insertQuestion(question);
            }
        }
        if ("FLASHCARD".equals(type)) {
            for (JsonNode c : root.path("cards")) {
                String front = c.path("front").asText("").trim();
                String back = c.path("back").asText("").trim();
                if (front.isBlank() || back.isBlank()) continue;
                Flashcard card = new Flashcard();
                card.setUserId(userId);
                card.setResourceId(resource.getId());
                card.setFront(front);
                card.setBack(back);
                card.setKnowledgePoint(c.path("knowledgePoint").asText(kp));
                knowledgeMapper.insertFlashcard(card);
            }
        }
        if ("ANIMATION".equals(type) && root.path("html").asText("").isBlank()) {
            throw new BizException(502, "生成结果缺少动画内容");
        }
        if ("MINDMAP".equals(type) && root.path("mermaid").asText("").isBlank()) {
            throw new BizException(502, "生成结果缺少思维导图内容");
        }
        return resource;
    }

    private void linkPlanTask(Long userId, Long planTaskId, LearningResource resource) {
        PlanTask task = planMapper.findTask(planTaskId);
        if (task == null) return;
        PlanModule module = planMapper.findModule(task.getModuleId());
        if (module == null) return;
        StudyPlan plan = planMapper.findById(module.getPlanId());
        if (plan == null || !plan.getUserId().equals(userId)) return;
        task.setResourceId(resource.getId());
        planMapper.updateTask(task);
    }

    private void updateTask(Long taskId, String status, int progress, String stage) {
        AiGenerationTask t = new AiGenerationTask();
        t.setId(taskId);
        t.setStatus(status);
        t.setProgress(progress);
        t.setStage(stage);
        chatMapper.updateGenerationTask(t);
    }

    private String schemaFor(String type) {
        return switch (type) {
            case "ARTICLE" -> "{\"title\":\"\",\"summary\":\"\",\"contentMd\":\"Markdown 正文，包含概念、例子、代码/图示说明、复杂度与易错点、自测\",\"outline\":[\"\"],\"takeaways\":[\"\"]}";
            case "QUIZ" -> "{\"title\":\"\",\"summary\":\"\",\"questions\":[{\"type\":\"SINGLE|TRUE_FALSE|SHORT\",\"stem\":\"\",\"options\":[\"A. \",\"B. \",\"C. \",\"D. \"],\"answer\":\"A 或 T/F 或关键词|备选\",\"analysis\":\"\",\"difficulty\":\"EASY|MEDIUM|HARD\",\"knowledgePoint\":\"\"}]}，至少 3 题，至少包含一道非选择题";
            case "MINDMAP" -> "{\"title\":\"\",\"summary\":\"\",\"mermaid\":\"graph TD 开头的 Mermaid 源码，节点文字用方括号包裹；文字里含括号、冒号等符号时必须用双引号包裹，例如 C1[\"第 i 层最多 2^(i-1) 个结点\"]\"}";
            case "ANIMATION" -> "{\"title\":\"\",\"summary\":\"\",\"html\":\"完整的单文件 HTML，含内联 CSS 和 JS，展示知识点过程，无外部依赖\"}";
            case "PODCAST" -> "{\"title\":\"\",\"summary\":\"\",\"durationMinutes\":4,\"sections\":[{\"title\":\"\",\"content\":\"可直接朗读的讲稿\"}]}";
            case "VIDEO_COURSE" -> "{\"title\":\"\",\"summary\":\"\"}";
            case "FLASHCARD" -> "{\"title\":\"\",\"summary\":\"\",\"cards\":[{\"front\":\"\",\"back\":\"\",\"knowledgePoint\":\"\"}]}，4-6 张";
            default -> "{}";
        };
    }

    private String suffix(String type) {
        return switch (type) {
            case "ARTICLE" -> " 图文讲义";
            case "QUIZ" -> " 分层练习";
            case "MINDMAP" -> " 思维导图";
            case "ANIMATION" -> " 教学动画";
            case "PODCAST" -> " 播客稿";
            case "VIDEO_COURSE" -> " 视频课程";
            case "FLASHCARD" -> " 记忆闪卡";
            default -> " 学习资源";
        };
    }

    private String typeLabel(String type) {
        return switch (type) {
            case "ARTICLE" -> "图文讲义";
            case "QUIZ" -> "分层练习";
            case "MINDMAP" -> "思维导图";
            case "ANIMATION" -> "教学动画";
            case "PODCAST" -> "播客稿";
            case "VIDEO_COURSE" -> "视频课程";
            case "FLASHCARD" -> "记忆闪卡";
            default -> "学习";
        };
    }

    private String trim(String text, int max) {
        return text.length() > max ? text.substring(0, max) : text;
    }

    private String stripFence(String text) {
        String t = text == null ? "" : text.trim();
        if (t.startsWith("```")) {
            int first = t.indexOf('\n');
            int last = t.lastIndexOf("```");
            if (first > 0 && last > first) {
                return t.substring(first + 1, last).trim();
            }
        }
        return t;
    }
}