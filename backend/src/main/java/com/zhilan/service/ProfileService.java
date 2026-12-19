package com.zhilan.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.ai.AiClient;
import com.zhilan.common.BizException;
import com.zhilan.dto.ProfileDtos;
import com.zhilan.entity.UserProfile;
import com.zhilan.mapper.ProfileMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProfileService {
    private static final String SYSTEM = "你是知澜智学的学习画像分析师，面向计算机类课程学生。根据访谈提取学习画像，只输出 JSON，字段包括 major, foundation, goal, learningStyle, weakPoints(字符串数组), strengths(字符串数组), dailyMinutes(整数), courseFocus。不要编造访谈中没有的信息。";

    private final ProfileMapper profileMapper;
    private final AiClient aiClient;
    private final AiUsageService usageService;
    private final ObjectMapper objectMapper;
    private final LogService logService;

    public ProfileDtos.ProfileVO get(Long userId) {
        UserProfile profile = profileMapper.findByUserId(userId);
        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setMajor("计算机科学与技术");
            profile.setDailyMinutes(60);
            profile.setCourseFocus("数据结构与算法");
            profile.setWeakPoints("[]");
            profile.setStrengths("[]");
            profile.setVersion(1);
            profileMapper.insert(profile);
        }
        return toVO(profile);
    }

    public ProfileDtos.ProfileVO getMine() {
        return get(SecurityUtils.userId());
    }

    public ProfileDtos.ProfileVO update(ProfileDtos.UpdateRequest req) {
        Long userId = SecurityUtils.userId();
        UserProfile profile = profileMapper.findByUserId(userId);
        if (profile == null) {
            get(userId);
            profile = profileMapper.findByUserId(userId);
        }
        if (req.major() != null) profile.setMajor(req.major().trim());
        if (req.foundation() != null) profile.setFoundation(req.foundation().trim());
        if (req.goal() != null) profile.setGoal(req.goal().trim());
        if (req.learningStyle() != null) profile.setLearningStyle(req.learningStyle().trim());
        if (req.dailyMinutes() != null) profile.setDailyMinutes(req.dailyMinutes());
        if (req.courseFocus() != null) profile.setCourseFocus(req.courseFocus().trim());
        if (req.weakPoints() != null) profile.setWeakPoints(writeList(req.weakPoints()));
        if (req.strengths() != null) profile.setStrengths(writeList(req.strengths()));
        profile.setVersion((profile.getVersion() == null ? 0 : profile.getVersion()) + 1);
        profileMapper.update(profile);
        logService.log(userId, "PROFILE", "UPDATE", "更新学习画像");
        return toVO(profileMapper.findByUserId(userId));
    }

    public ProfileDtos.ProfileVO analyze(ProfileDtos.AnalyzeRequest req) {
        Long userId = SecurityUtils.userId();
        UserProfile current = profileMapper.findByUserId(userId);
        String courseFocus = current == null || current.getCourseFocus() == null || current.getCourseFocus().isBlank()
                ? "数据结构与算法" : current.getCourseFocus();
        String prompt = "意向课程：" + courseFocus + "\n访谈内容：\n" + req.content();
        long start = System.currentTimeMillis();
        AiClient.AiResult result;
        try {
            result = aiClient.chat("profile", SYSTEM, prompt, true);
            usageService.record(userId, "profile", result, start, true);
        } catch (RuntimeException e) {
            usageService.record(userId, "profile", null, start, false);
            throw e;
        }
        try {
            JsonNode node = objectMapper.readTree(stripFence(result.content()));
            if (current == null) {
                get(userId);
                current = profileMapper.findByUserId(userId);
            }
            current.setMajor(text(node, "major", current.getMajor()));
            current.setFoundation(text(node, "foundation", ""));
            current.setGoal(text(node, "goal", ""));
            current.setLearningStyle(text(node, "learningStyle", ""));
            current.setWeakPoints(writeNodeList(node.path("weakPoints")));
            current.setStrengths(writeNodeList(node.path("strengths")));
            current.setDailyMinutes(node.path("dailyMinutes").asInt(current.getDailyMinutes() == null ? 60 : current.getDailyMinutes()));
            current.setCourseFocus(text(node, "courseFocus", courseFocus));
            current.setVersion((current.getVersion() == null ? 0 : current.getVersion()) + 1);
            profileMapper.update(current);
            logService.log(userId, "PROFILE", "ANALYZE", "通过访谈更新学习画像");
            return toVO(profileMapper.findByUserId(userId));
        } catch (Exception e) {
            throw new BizException(502, "画像分析结果格式异常，请重试");
        }
    }

    private String text(JsonNode node, String field, String fallback) {
        String value = node.path(field).asText("");
        return value.isBlank() ? (fallback == null ? "" : fallback) : value;
    }

    private String writeNodeList(JsonNode node) {
        List<String> list = new ArrayList<>();
        if (node.isArray()) {
            node.forEach(n -> {
                String v = n.asText("").trim();
                if (!v.isEmpty()) list.add(v);
            });
        }
        return writeList(list);
    }

    private String writeList(List<String> list) {
        try {
            return objectMapper.writeValueAsString(list == null ? List.of() : list);
        } catch (Exception e) {
            return "[]";
        }
    }

    private List<String> readList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            return List.of();
        }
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

    private ProfileDtos.ProfileVO toVO(UserProfile p) {
        return new ProfileDtos.ProfileVO(p.getUserId(), p.getMajor(), p.getFoundation(), p.getGoal(),
                p.getLearningStyle(), readList(p.getWeakPoints()), readList(p.getStrengths()),
                p.getDailyMinutes(), p.getCourseFocus(), p.getVersion());
    }
}