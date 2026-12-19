package com.zhilan.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.ai.AiClient;
import com.zhilan.common.BizException;
import com.zhilan.dto.QuizDtos;
import com.zhilan.entity.*;
import com.zhilan.mapper.AnalyticsMapper;
import com.zhilan.mapper.QuizMapper;
import com.zhilan.mapper.ResourceMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class QuizService {
    private static final String EXPLAIN_SYSTEM = "你是知澜智学的计算机课程辅导老师。针对错题，先用一句话指出错因，再分步骤讲清正确思路，最后给一个同类自测问题。语言简洁，不要输出 Markdown 代码块围栏。";

    private final QuizMapper quizMapper;
    private final ResourceMapper resourceMapper;
    private final AnalyticsMapper analyticsMapper;
    private final AiClient aiClient;
    private final AiUsageService usageService;
    private final ObjectMapper objectMapper;
    private final LogService logService;

    @Transactional
    public Map<String, Object> submit(Long resourceId, QuizDtos.SubmitRequest req) {
        Long userId = SecurityUtils.userId();
        LearningResource resource = resourceMapper.findById(resourceId);
        if (resource == null || !resource.getUserId().equals(userId)) {
            throw new BizException(404, "练习不存在");
        }
        List<QuizQuestion> questions = quizMapper.listByResource(resourceId);
        if (questions.isEmpty()) {
            throw new BizException("这份练习还没有题目");
        }
        Map<Long, String> answerMap = new HashMap<>();
        for (QuizDtos.AnswerItem item : req.answers()) {
            if (item.questionId() != null) {
                answerMap.put(item.questionId(), item.answer() == null ? "" : item.answer().trim());
            }
        }
        List<Map<String, Object>> details = new ArrayList<>();
        List<Map<String, Object>> answerRecords = new ArrayList<>();
        int correctCount = 0;
        for (QuizQuestion q : questions) {
            String userAnswer = answerMap.getOrDefault(q.getId(), "");
            boolean correct = grade(q, userAnswer);
            if (correct) correctCount++;
            if (!correct) {
                WrongQuestion wrong = new WrongQuestion();
                wrong.setUserId(userId);
                wrong.setQuestionId(q.getId());
                wrong.setWrongAnswer(userAnswer);
                quizMapper.upsertWrong(wrong);
            }
            Map<String, Object> detail = new LinkedHashMap<>();
            detail.put("questionId", q.getId());
            detail.put("stem", q.getStem());
            detail.put("type", q.getType());
            detail.put("knowledgePoint", q.getKnowledgePoint());
            try {
                detail.put("options", q.getOptionsJson() == null ? List.of() : objectMapper.readValue(q.getOptionsJson(), List.class));
            } catch (Exception e) {
                detail.put("options", List.of());
            }
            detail.put("yourAnswer", userAnswer);
            detail.put("correctAnswer", q.getAnswer());
            detail.put("correct", correct);
            detail.put("analysis", q.getAnalysis());
            details.add(detail);
            Map<String, Object> ar = new LinkedHashMap<>();
            ar.put("questionId", q.getId());
            ar.put("answer", userAnswer);
            ar.put("correct", correct);
            answerRecords.add(ar);
        }
        int score = (int) Math.round(correctCount * 100.0 / questions.size());
        int wrongCount = questions.size() - correctCount;
        QuizAttempt attempt = new QuizAttempt();
        attempt.setUserId(userId);
        attempt.setResourceId(resourceId);
        attempt.setScore(score);
        attempt.setWrongCount(wrongCount);
        try {
            attempt.setAnswersJson(objectMapper.writeValueAsString(answerRecords));
        } catch (Exception e) {
            attempt.setAnswersJson("[]");
        }
        quizMapper.insertAttempt(attempt);

        StudyRecord record = new StudyRecord();
        record.setUserId(userId);
        record.setResourceId(resourceId);
        record.setPlanId(resource.getPlanId());
        record.setAction("QUIZ");
        record.setDurationSeconds(0);
        record.setScore(score);
        analyticsMapper.insertStudyRecord(record);

        logService.log(userId, "QUIZ", "SUBMIT", "提交练习：" + resource.getTitle() + "，得分 " + score);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("attemptId", attempt.getId());
        result.put("resourceId", resourceId);
        result.put("score", score);
        result.put("total", questions.size());
        result.put("correctCount", correctCount);
        result.put("wrongCount", wrongCount);
        result.put("details", details);
        return result;
    }

    public List<Map<String, Object>> listWrong(Integer mastered) {
        Long userId = SecurityUtils.userId();
        List<WrongQuestion> rows = quizMapper.listWrong(userId, mastered);
        List<Map<String, Object>> list = new ArrayList<>();
        for (WrongQuestion w : rows) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", w.getId());
            map.put("questionId", w.getQuestionId());
            map.put("resourceId", w.getResourceId());
            map.put("stem", w.getStem());
            map.put("type", w.getType());
            map.put("difficulty", w.getDifficulty());
            map.put("knowledgePoint", w.getKnowledgePoint());
            try {
                map.put("options", w.getOptionsJson() == null ? List.of() : objectMapper.readValue(w.getOptionsJson(), List.class));
            } catch (Exception e) {
                map.put("options", List.of());
            }
            map.put("wrongAnswer", w.getWrongAnswer());
            map.put("answer", w.getAnswer());
            map.put("analysis", w.getAnalysis());
            map.put("reviewCount", w.getReviewCount());
            map.put("mastered", w.getMastered() != null && w.getMastered() == 1);
            map.put("lastReviewAt", w.getLastReviewAt());
            map.put("createdAt", w.getCreatedAt());
            list.add(map);
        }
        return list;
    }

    public Map<String, Object> reviewWrong(Long id, QuizDtos.ReviewRequest req) {
        Long userId = SecurityUtils.userId();
        WrongQuestion w = quizMapper.findWrong(id);
        if (w == null || !w.getUserId().equals(userId)) {
            throw new BizException(404, "错题不存在");
        }
        int mastered = Boolean.TRUE.equals(req.mastered()) ? 1 : 0;
        quizMapper.updateWrongReview(id, mastered);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("mastered", mastered == 1);
        return map;
    }

    public String explainWrong(Long id) {
        Long userId = SecurityUtils.userId();
        WrongQuestion w = quizMapper.findWrong(id);
        if (w == null || !w.getUserId().equals(userId)) {
            throw new BizException(404, "错题不存在");
        }
        String prompt = "知识点：" + (w.getKnowledgePoint() == null ? "计算机课程" : w.getKnowledgePoint())
                + "\n题型：" + w.getType()
                + "\n题干：" + w.getStem()
                + "\n学生答案：" + (w.getWrongAnswer() == null || w.getWrongAnswer().isBlank() ? "未作答" : w.getWrongAnswer())
                + "\n正确答案：" + w.getAnswer()
                + "\n参考解析：" + (w.getAnalysis() == null ? "" : w.getAnalysis())
                + "\n请讲解这道错题。";
        long start = System.currentTimeMillis();
        AiClient.AiResult result;
        try {
            result = aiClient.chat("explain", EXPLAIN_SYSTEM, prompt, false);
            usageService.record(userId, "explain", result, start, true);
        } catch (RuntimeException e) {
            usageService.record(userId, "explain", null, start, false);
            throw e;
        }
        return result.content();
    }

    private boolean grade(QuizQuestion q, String userAnswer) {
        String expected = q.getAnswer() == null ? "" : q.getAnswer().trim();
        String actual = userAnswer == null ? "" : userAnswer.trim();
        String type = q.getType() == null ? "SINGLE" : q.getType().toUpperCase();
        if ("SINGLE".equals(type) || "TRUE_FALSE".equals(type)) {
            return normalizeChoice(actual).equals(normalizeChoice(expected));
        }
        String normActual = normalizeText(actual);
        if (normActual.isEmpty()) {
            return false;
        }
        for (String token : expected.split("\\|")) {
            String normToken = normalizeText(token);
            if (!normToken.isEmpty() && (normActual.equals(normToken) || normActual.contains(normToken))) {
                return true;
            }
        }
        return false;
    }

    private String normalizeChoice(String value) {
        String v = value == null ? "" : value.trim().toUpperCase();
        if (v.length() > 1 && (v.startsWith("A.") || v.startsWith("B.") || v.startsWith("C.") || v.startsWith("D."))) {
            v = v.substring(0, 1);
        }
        if (v.equals("正确") || v.equals("对")) return "T";
        if (v.equals("错误") || v.equals("错")) return "F";
        return v;
    }

    private String normalizeText(String value) {
        if (value == null) return "";
        return value.toLowerCase().replaceAll("[\\s，。；、,.；:：()（）\\[\\]【】\"'`]+", "");
    }
}