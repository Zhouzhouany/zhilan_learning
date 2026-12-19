package com.zhilan.service;

import com.zhilan.entity.KgNode;
import com.zhilan.entity.LearningResource;
import com.zhilan.entity.ResourceProgress;
import com.zhilan.mapper.AnalyticsMapper;
import com.zhilan.mapper.KnowledgeMapper;
import com.zhilan.mapper.PlanMapper;
import com.zhilan.mapper.QuizMapper;
import com.zhilan.mapper.ResourceMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final AnalyticsMapper analyticsMapper;
    private final ResourceMapper resourceMapper;
    private final PlanMapper planMapper;
    private final QuizMapper quizMapper;
    private final KnowledgeMapper knowledgeMapper;

    public Map<String, Object> overview() {
        Long userId = SecurityUtils.userId();
        long todaySeconds = analyticsMapper.sumSecondsToday(userId);
        long weekSeconds = analyticsMapper.sumSecondsWeek(userId);
        int totalTasks = planMapper.countTasksByUser(userId);
        int doneTasks = planMapper.countDoneTasksByUser(userId);
        long completedResources = resourceMapper.countCompleted(userId);
        long generatedResources = resourceMapper.countGenerated(userId);
        long wrongTotal = quizMapper.countWrongByUser(userId);
        long wrongUnmastered = quizMapper.countUnmasteredWrong(userId);
        List<String> dates = analyticsMapper.activeDates(userId);
        int taskProgress = totalTasks == 0 ? 0 : (int) Math.round(doneTasks * 100.0 / totalTasks);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("todaySeconds", todaySeconds);
        result.put("todayMinutes", Math.round(todaySeconds / 60.0));
        result.put("weekSeconds", weekSeconds);
        result.put("weekMinutes", Math.round(weekSeconds / 60.0));
        result.put("totalTasks", totalTasks);
        result.put("doneTasks", doneTasks);
        result.put("taskProgress", taskProgress);
        result.put("completedResources", completedResources);
        result.put("generatedResources", generatedResources);
        result.put("wrongTotal", wrongTotal);
        result.put("wrongUnmastered", wrongUnmastered);
        result.put("studyDays", dates.size());
        result.put("streakDays", calcStreak(dates));
        result.put("todayTasks", planMapper.listUpcomingTasks(userId, 5));
        List<LearningResource> recent = resourceMapper.list(userId, null, null, 0, 5);
        List<Map<String, Object>> recentResources = new ArrayList<>();
        for (LearningResource r : recent) {
            ResourceProgress p = resourceMapper.findProgress(userId, r.getId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("type", r.getType());
            item.put("title", r.getTitle());
            item.put("summary", r.getSummary());
            item.put("course", r.getCourse());
            item.put("knowledgePoint", r.getKnowledgePoint());
            item.put("planId", r.getPlanId());
            item.put("createdAt", r.getCreatedAt());
            item.put("progress", p == null || p.getProgress() == null ? 0 : p.getProgress());
            item.put("completed", p != null && p.getCompleted() != null && p.getCompleted() == 1);
            recentResources.add(item);
        }
        result.put("recentResources", recentResources);
        result.put("plans", planMapper.listByUser(userId));
        return result;
    }

    public List<Map<String, Object>> trends(int days) {
        Long userId = SecurityUtils.userId();
        int d = Math.min(30, Math.max(1, days));
        List<Map<String, Object>> rows = analyticsMapper.trend(userId, d - 1);
        Map<String, Long> byDay = new HashMap<>();
        for (Map<String, Object> row : rows) {
            Object day = row.get("day");
            Object seconds = row.get("seconds");
            byDay.put(String.valueOf(day), seconds == null ? 0L : ((Number) seconds).longValue());
        }
        List<Map<String, Object>> result = new ArrayList<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        for (int i = d - 1; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            String key = date.format(fmt);
            long seconds = byDay.getOrDefault(key, 0L);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", key);
            item.put("label", (date.getMonthValue()) + "/" + date.getDayOfMonth());
            item.put("seconds", seconds);
            item.put("minutes", Math.round(seconds / 60.0));
            result.add(item);
        }
        return result;
    }

    public Map<String, Object> reports() {
        Long userId = SecurityUtils.userId();
        List<Map<String, Object>> distribution = resourceMapper.typeDistribution(userId);
        List<KgNode> nodes = knowledgeMapper.listNodes(userId, null);
        List<Map<String, Object>> mastery = new ArrayList<>();
        for (KgNode n : nodes.stream().limit(12).toList()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", n.getName());
            m.put("subject", n.getSubject());
            m.put("mastery", n.getMastery());
            mastery.add(m);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("distribution", distribution);
        result.put("mastery", mastery);
        result.put("trends", trends(7));
        return result;
    }

    private int calcStreak(List<String> dates) {
        if (dates == null || dates.isEmpty()) return 0;
        Set<String> set = new HashSet<>(dates);
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        LocalDate cursor = LocalDate.now();
        if (!set.contains(cursor.format(fmt))) {
            cursor = cursor.minusDays(1);
            if (!set.contains(cursor.format(fmt))) return 0;
        }
        int streak = 0;
        while (set.contains(cursor.format(fmt))) {
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }
}