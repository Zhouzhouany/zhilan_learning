package com.zhilan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.ai.AiClient;
import com.zhilan.common.BizException;
import com.zhilan.dto.PlanDtos;
import com.zhilan.entity.PlanModule;
import com.zhilan.entity.PlanTask;
import com.zhilan.entity.StudyPlan;
import com.zhilan.mapper.PlanMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PlanService {
    private static final String SYSTEM = "你是知澜智学的学习规划师，面向计算机类课程。根据学生课程、目标、截止时间和每日时长生成阶段式学习计划。只输出 JSON：{\"title\":\"...\",\"subject\":\"...\",\"goal\":\"...\",\"dailyMinutes\":60,\"modules\":[{\"title\":\"...\",\"description\":\"...\",\"estimatedMinutes\":90,\"tasks\":[{\"title\":\"...\",\"type\":\"STUDY\"}]}]}。模块 3-5 个，每个模块 2-4 个任务，任务 type 取 STUDY/QUIZ/MINDMAP。内容要贴合计算机课程，不要空话。";

    private final PlanMapper planMapper;
    private final AiClient aiClient;
    private final AiUsageService usageService;
    private final ObjectMapper objectMapper;
    private final LogService logService;

    public List<StudyPlan> listMine() {
        return planMapper.listByUser(SecurityUtils.userId());
    }

    public Map<String, Object> detail(Long planId) {
        Long userId = SecurityUtils.userId();
        StudyPlan plan = requireOwnedPlan(userId, planId);
        return buildDetail(plan);
    }

    public PlanDtos.DraftResponse draft(PlanDtos.DraftRequest req) {
        Long userId = SecurityUtils.userId();
        int daily = req.dailyMinutes() == null ? 60 : Math.max(10, req.dailyMinutes());
        String prompt = "课程：" + req.subject().trim() + "\n目标：" + req.goal().trim()
                + "\n截止日期：" + (req.deadline() == null ? "未指定" : req.deadline())
                + "\n每日时长：" + daily + " 分钟\n请生成学习计划草案。";
        long start = System.currentTimeMillis();
        AiClient.AiResult result;
        try {
            result = aiClient.chat("planner", SYSTEM, prompt, true);
            usageService.record(userId, "planner", result, start, true);
        } catch (RuntimeException e) {
            usageService.record(userId, "planner", null, start, false);
            throw e;
        }
        try {
            JsonNode root = objectMapper.readTree(stripFence(result.content()));
            String title = root.path("title").asText(req.title() == null || req.title().isBlank()
                    ? req.subject().trim() + "学习计划" : req.title().trim());
            List<PlanDtos.ModuleDraft> modules = new ArrayList<>();
            for (JsonNode m : root.path("modules")) {
                List<PlanDtos.TaskDraft> tasks = new ArrayList<>();
                for (JsonNode t : m.path("tasks")) {
                    String taskTitle = t.isTextual() ? t.asText() : t.path("title").asText("");
                    if (!taskTitle.isBlank()) {
                        String type = t.isTextual() ? "STUDY" : t.path("type").asText("STUDY").toUpperCase();
                        if (!List.of("STUDY", "QUIZ", "MINDMAP", "READ", "PRACTICE").contains(type)) {
                            type = "STUDY";
                        }
                        tasks.add(new PlanDtos.TaskDraft(taskTitle, type));
                    }
                }
                String moduleTitle = m.path("title").asText("");
                if (!moduleTitle.isBlank()) {
                    modules.add(new PlanDtos.ModuleDraft(moduleTitle, m.path("description").asText(""),
                            m.path("estimatedMinutes").asInt(90), tasks));
                }
            }
            if (modules.isEmpty()) {
                throw new BizException(502, "AI 返回的计划为空，请重试");
            }
            return new PlanDtos.DraftResponse(title, req.subject().trim(), req.goal().trim(),
                    req.deadline(), daily, modules);
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(502, "计划草案格式异常，请重试");
        }
    }

    @Transactional
    public Map<String, Object> create(PlanDtos.CreateRequest req) {
        Long userId = SecurityUtils.userId();
        StudyPlan plan = new StudyPlan();
        plan.setUserId(userId);
        plan.setTitle(req.title().trim());
        plan.setSubject(req.subject().trim());
        plan.setGoal(req.goal());
        plan.setDeadline(parseDate(req.deadline()));
        plan.setDailyMinutes(req.dailyMinutes() == null ? 60 : req.dailyMinutes());
        plan.setStatus("ACTIVE");
        plan.setProgress(0);
        planMapper.insertPlan(plan);

        int moduleOrder = 1;
        for (PlanDtos.ModuleDraft md : req.modules()) {
            if (md.title() == null || md.title().isBlank()) {
                continue;
            }
            PlanModule module = new PlanModule();
            module.setPlanId(plan.getId());
            module.setTitle(md.title().trim());
            module.setDescription(md.description());
            module.setSortOrder(moduleOrder++);
            module.setEstimatedMinutes(md.estimatedMinutes() == null ? 60 : Math.max(10, md.estimatedMinutes()));
            module.setStatus("TODO");
            module.setMastery(0);
            planMapper.insertModule(module);
            int taskOrder = 1;
            if (md.tasks() != null) {
                for (PlanDtos.TaskDraft td : md.tasks()) {
                    if (td.title() == null || td.title().isBlank()) {
                        continue;
                    }
                    PlanTask task = new PlanTask();
                    task.setModuleId(module.getId());
                    task.setTitle(td.title().trim());
                    task.setType(normalizeType(td.type()));
                    task.setStatus("TODO");
                    task.setSortOrder(taskOrder++);
                    planMapper.insertTask(task);
                }
            }
        }
        logService.log(userId, "PLAN", "CREATE", "创建学习计划：" + plan.getTitle());
        return buildDetail(planMapper.findById(plan.getId()));
    }

    @Transactional
    public Map<String, Object> updateTask(Long taskId, PlanDtos.TaskUpdateRequest req) {
        Long userId = SecurityUtils.userId();
        PlanTask task = planMapper.findTask(taskId);
        if (task == null) {
            throw new BizException(404, "任务不存在");
        }
        PlanModule module = planMapper.findModule(task.getModuleId());
        StudyPlan plan = module == null ? null : requireOwnedPlan(userId, module.getPlanId());
        if (plan == null) {
            throw new BizException(404, "任务不属于当前用户");
        }
        String status = req.status().toUpperCase();
        if (!List.of("TODO", "DOING", "DONE").contains(status)) {
            throw new BizException("任务状态不正确");
        }
        task.setStatus(status);
        if (req.resourceId() != null) {
            task.setResourceId(req.resourceId());
        }
        planMapper.updateTask(task);
        recalcModule(module.getId());
        recalcPlan(plan.getId());
        logService.log(userId, "PLAN", "TASK", "更新任务状态：" + task.getTitle() + " -> " + status);
        return buildDetail(planMapper.findById(plan.getId()));
    }

    @Transactional
    public void delete(Long planId) {
        Long userId = SecurityUtils.userId();
        StudyPlan plan = requireOwnedPlan(userId, planId);
        planMapper.deletePlan(plan.getId());
        logService.log(userId, "PLAN", "DELETE", "删除学习计划：" + plan.getTitle());
    }

    public void recalcPlan(Long planId) {
        int total = planMapper.countTasksByPlan(planId);
        int done = planMapper.countDoneTasksByPlan(planId);
        int progress = total == 0 ? 0 : (int) Math.round(done * 100.0 / total);
        planMapper.updateProgress(planId, progress);
        StudyPlan plan = planMapper.findById(planId);
        if (plan != null) {
            plan.setStatus(total > 0 && done == total ? "COMPLETED" : "ACTIVE");
            planMapper.updatePlan(plan);
        }
    }

    public void recalcModule(Long moduleId) {
        PlanModule module = planMapper.findModule(moduleId);
        if (module == null) {
            return;
        }
        List<PlanTask> tasks = planMapper.listTasksByPlan(module.getPlanId()).stream()
                .filter(t -> moduleId.equals(t.getModuleId())).toList();
        if (tasks.isEmpty()) {
            return;
        }
        long done = tasks.stream().filter(t -> "DONE".equals(t.getStatus())).count();
        long doing = tasks.stream().filter(t -> "DOING".equals(t.getStatus())).count();
        module.setStatus(done == tasks.size() ? "DONE" : (done > 0 || doing > 0 ? "DOING" : "TODO"));
        module.setMastery((int) Math.round(done * 100.0 / tasks.size()));
        planMapper.updateModule(module);
    }

    public StudyPlan requireOwnedPlan(Long userId, Long planId) {
        StudyPlan plan = planMapper.findById(planId);
        if (plan == null || !plan.getUserId().equals(userId)) {
            throw new BizException(404, "学习计划不存在");
        }
        return plan;
    }

    private Map<String, Object> buildDetail(StudyPlan plan) {
        List<PlanModule> modules = planMapper.listModules(plan.getId());
        List<PlanTask> tasks = planMapper.listTasksByPlan(plan.getId());
        List<Map<String, Object>> moduleVOs = new ArrayList<>();
        for (PlanModule module : modules) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", module.getId());
            m.put("planId", module.getPlanId());
            m.put("title", module.getTitle());
            m.put("description", module.getDescription());
            m.put("sortOrder", module.getSortOrder());
            m.put("estimatedMinutes", module.getEstimatedMinutes());
            m.put("status", module.getStatus());
            m.put("mastery", module.getMastery());
            m.put("tasks", tasks.stream().filter(t -> module.getId().equals(t.getModuleId())).toList());
            moduleVOs.add(m);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("plan", plan);
        result.put("modules", moduleVOs);
        return result;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new BizException("截止日期格式应为 YYYY-MM-DD");
        }
    }

    private String normalizeType(String type) {
        if (type == null || type.isBlank()) {
            return "STUDY";
        }
        String t = type.toUpperCase();
        return List.of("STUDY", "QUIZ", "MINDMAP", "READ", "PRACTICE").contains(t) ? t : "STUDY";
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