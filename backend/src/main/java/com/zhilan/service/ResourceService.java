package com.zhilan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.common.BizException;
import com.zhilan.common.PageResult;
import com.zhilan.dto.ResourceDtos;
import com.zhilan.entity.*;
import com.zhilan.mapper.*;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ResourceService {
    private static final List<String> TYPES = List.of("ARTICLE", "QUIZ", "MINDMAP", "ANIMATION", "PODCAST", "VIDEO_COURSE", "FLASHCARD");

    private final ResourceMapper resourceMapper;
    private final QuizMapper quizMapper;
    private final ChatMapper chatMapper;
    private final KnowledgeMapper knowledgeMapper;
    private final AnalyticsMapper analyticsMapper;
    private final PlanMapper planMapper;
    private final PlanService planService;
    private final ResourceGenerationService generationService;
    private final ObjectMapper objectMapper;
    private final LogService logService;

    @Value("${ai.daily-token-limit:80000}")
    private long dailyTokenLimit;

    public PageResult<Map<String, Object>> list(String type, String keyword, int page, int size) {
        Long userId = SecurityUtils.userId();
        int p = Math.max(1, page);
        int s = Math.min(50, Math.max(1, size));
        String q = keyword == null ? null : keyword.trim();
        String t = type == null ? null : type.trim().toUpperCase();
        List<LearningResource> rows = resourceMapper.list(userId, t, q, (p - 1) * s, s);
        long total = resourceMapper.count(userId, t, q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (LearningResource r : rows) {
            list.add(buildListItem(userId, r));
        }
        return new PageResult<>(list, total, p, s);
    }

    public Map<String, Object> detail(Long id) {
        Long userId = SecurityUtils.userId();
        LearningResource resource = requireOwned(userId, id);
        return buildDetail(userId, resource);
    }

    public ResourceDtos.GenerateResponse generate(ResourceDtos.GenerateRequest req) {
        Long userId = SecurityUtils.userId();
        String type = req.type().trim().toUpperCase();
        if (!TYPES.contains(type)) {
            throw new BizException("不支持的资源类型");
        }
        if (!"VIDEO_COURSE".equals(type)) {
            long used = chatMapper.sumTokensToday(userId);
            if (used >= dailyTokenLimit) {
                throw new BizException(429, "今日 AI Token 额度已用完，明天会自动恢复，或联系管理员调高额度");
            }
        }
        AiGenerationTask task = new AiGenerationTask();
        task.setUserId(userId);
        task.setResourceType(type);
        task.setCourse(req.course().trim());
        task.setKnowledgePoint(req.knowledgePoint().trim());
        task.setStatus("PENDING");
        task.setProgress(0);
        task.setStage("排队中");
        try {
            task.setPrompt(objectMapper.writeValueAsString(req));
        } catch (Exception e) {
            task.setPrompt("{}");
        }
        chatMapper.insertGenerationTask(task);
        generationService.run(task.getId());
        return new ResourceDtos.GenerateResponse(task.getId());
    }

    public AiGenerationTask task(Long taskId) {
        AiGenerationTask task = chatMapper.findGenerationTask(taskId);
        if (task == null || !task.getUserId().equals(SecurityUtils.userId())) {
            throw new BizException(404, "生成任务不存在");
        }
        return task;
    }

    @Transactional
    public Map<String, Object> complete(Long id, ResourceDtos.CompleteRequest req) {
        Long userId = SecurityUtils.userId();
        LearningResource resource = requireOwned(userId, id);
        int progress = req.progress() == null ? 100 : Math.max(0, Math.min(100, req.progress()));
        int duration = req.durationSeconds() == null ? 300 : Math.max(1, Math.min(7200, req.durationSeconds()));
        int completed = progress >= 100 ? 1 : 0;

        ResourceProgress rp = new ResourceProgress();
        rp.setUserId(userId);
        rp.setResourceId(id);
        rp.setProgress(progress);
        rp.setDurationSeconds(duration);
        rp.setCompleted(completed);
        resourceMapper.upsertProgress(rp);

        StudyRecord record = new StudyRecord();
        record.setUserId(userId);
        record.setResourceId(id);
        record.setPlanId(resource.getPlanId());
        record.setAction(completed == 1 ? "READ" : "VIEW");
        record.setDurationSeconds(duration);
        analyticsMapper.insertStudyRecord(record);

        planMapper.markTasksDoneByResource(userId, id);
        if (resource.getPlanId() != null) {
            planService.recalcPlan(resource.getPlanId());
        }
        if (completed == 1 && resource.getKnowledgePoint() != null && !resource.getKnowledgePoint().isBlank()) {
            knowledgeMapper.updateNodeMastery(userId, resource.getKnowledgePoint(), 55);
        }
        logService.log(userId, "RESOURCE", "COMPLETE", "学习资源：" + resource.getTitle());
        return buildDetail(userId, resourceMapper.findById(id));
    }

    public void delete(Long id) {
        Long userId = SecurityUtils.userId();
        LearningResource resource = requireOwned(userId, id);
        resourceMapper.delete(id);
        logService.log(userId, "RESOURCE", "DELETE", "删除资源：" + resource.getTitle());
    }

    private LearningResource requireOwned(Long userId, Long id) {
        LearningResource resource = resourceMapper.findById(id);
        if (resource == null || !resource.getUserId().equals(userId)) {
            throw new BizException(404, "学习资源不存在");
        }
        return resource;
    }

    private Map<String, Object> buildListItem(Long userId, LearningResource r) {
        ResourceProgress p = resourceMapper.findProgress(userId, r.getId());
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", r.getId());
        map.put("type", r.getType());
        map.put("title", r.getTitle());
        map.put("summary", r.getSummary());
        map.put("course", r.getCourse());
        map.put("knowledgePoint", r.getKnowledgePoint());
        map.put("status", r.getStatus());
        map.put("planId", r.getPlanId());
        map.put("progress", p == null ? 0 : p.getProgress());
        map.put("completed", p != null && p.getCompleted() != null && p.getCompleted() == 1);
        map.put("lastViewedAt", p == null ? null : p.getLastViewedAt());
        map.put("createdAt", r.getCreatedAt());
        return map;
    }

    private Map<String, Object> buildDetail(Long userId, LearningResource r) {
        Map<String, Object> map = buildListItem(userId, r);
        map.put("contentMd", r.getContentMd());
        map.put("moduleId", r.getModuleId());
        map.put("taskId", r.getTaskId());
        try {
            map.put("content", r.getContentJson() == null || r.getContentJson().isBlank()
                    ? objectMapper.createObjectNode() : objectMapper.readTree(r.getContentJson()));
        } catch (Exception e) {
            map.put("content", objectMapper.createObjectNode());
        }
        if ("QUIZ".equals(r.getType())) {
            List<Map<String, Object>> questions = new ArrayList<>();
            for (QuizQuestion q : quizMapper.listByResource(r.getId())) {
                Map<String, Object> qm = new LinkedHashMap<>();
                qm.put("id", q.getId());
                qm.put("type", q.getType());
                qm.put("stem", q.getStem());
                qm.put("difficulty", q.getDifficulty());
                qm.put("knowledgePoint", q.getKnowledgePoint());
                try {
                    qm.put("options", q.getOptionsJson() == null ? List.of() : objectMapper.readValue(q.getOptionsJson(), List.class));
                } catch (Exception e) {
                    qm.put("options", List.of());
                }
                questions.add(qm);
            }
            map.put("questions", questions);
        }
        return map;
    }
}