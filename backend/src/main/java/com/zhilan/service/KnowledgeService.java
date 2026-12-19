package com.zhilan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.ai.AiClient;
import com.zhilan.common.BizException;
import com.zhilan.dto.KnowledgeDtos;
import com.zhilan.entity.Flashcard;
import com.zhilan.entity.KgEdge;
import com.zhilan.entity.KgNode;
import com.zhilan.entity.Note;
import com.zhilan.mapper.KnowledgeMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class KnowledgeService {
    private static final String GRAPH_SYSTEM = "你是知澜智学的知识图谱构建器。根据计算机课程资源和知识点抽取 3-5 个概念及关系，只输出 JSON：{\"nodes\":[{\"name\":\"...\",\"description\":\"...\"}],\"edges\":[{\"source\":\"...\",\"target\":\"...\",\"relation\":\"包含|先修|相关\"}]}。节点名称简洁、不重复，边只引用 nodes 中的名称。";

    private final KnowledgeMapper knowledgeMapper;
    private final AiClient aiClient;
    private final AiUsageService usageService;
    private final ObjectMapper objectMapper;
    private final LogService logService;
    private final PlanService planService;

    public List<Note> listNotes(Long planId, Long resourceId) {
        return knowledgeMapper.listNotes(SecurityUtils.userId(), planId, resourceId);
    }

    public Note createNote(KnowledgeDtos.NoteRequest req) {
        Long userId = SecurityUtils.userId();
        Note note = new Note();
        note.setUserId(userId);
        note.setPlanId(req.planId());
        note.setResourceId(req.resourceId());
        note.setTitle(req.title().trim());
        note.setContent(req.content());
        note.setTags(req.tags());
        knowledgeMapper.insertNote(note);
        return knowledgeMapper.findNote(note.getId());
    }

    public Note updateNote(Long id, KnowledgeDtos.NoteRequest req) {
        Long userId = SecurityUtils.userId();
        Note note = knowledgeMapper.findNote(id);
        if (note == null || !note.getUserId().equals(userId)) {
            throw new BizException(404, "笔记不存在");
        }
        note.setTitle(req.title().trim());
        note.setContent(req.content());
        note.setTags(req.tags());
        if (req.planId() != null) note.setPlanId(req.planId());
        if (req.resourceId() != null) note.setResourceId(req.resourceId());
        knowledgeMapper.updateNote(note);
        return knowledgeMapper.findNote(id);
    }

    public void deleteNote(Long id) {
        Note note = knowledgeMapper.findNote(id);
        if (note == null || !note.getUserId().equals(SecurityUtils.userId())) {
            throw new BizException(404, "笔记不存在");
        }
        knowledgeMapper.deleteNote(id);
    }

    public List<Flashcard> listFlashcards(boolean dueOnly) {
        return knowledgeMapper.listFlashcards(SecurityUtils.userId(), dueOnly);
    }

    public Flashcard createFlashcard(KnowledgeDtos.FlashcardRequest req) {
        Flashcard card = new Flashcard();
        card.setUserId(SecurityUtils.userId());
        card.setResourceId(req.resourceId());
        card.setFront(req.front().trim());
        card.setBack(req.back().trim());
        card.setKnowledgePoint(req.knowledgePoint());
        knowledgeMapper.insertFlashcard(card);
        return knowledgeMapper.findFlashcard(card.getId());
    }

    public void deleteFlashcard(Long id) {
        Flashcard card = knowledgeMapper.findFlashcard(id);
        if (card == null || !card.getUserId().equals(SecurityUtils.userId())) {
            throw new BizException(404, "闪卡不存在");
        }
        knowledgeMapper.deleteFlashcard(id);
    }

    public Flashcard reviewFlashcard(Long id, KnowledgeDtos.FlashcardReviewRequest req) {
        Flashcard card = knowledgeMapper.findFlashcard(id);
        if (card == null || !card.getUserId().equals(SecurityUtils.userId())) {
            throw new BizException(404, "闪卡不存在");
        }
        String result = req.result().toUpperCase();
        BigDecimal ease = card.getEase() == null ? BigDecimal.valueOf(2.5) : card.getEase();
        int count = card.getReviewCount() == null ? 0 : card.getReviewCount();
        LocalDateTime next;
        if ("AGAIN".equals(result)) {
            ease = ease.subtract(BigDecimal.valueOf(0.2)).max(BigDecimal.valueOf(1.3));
            next = LocalDateTime.now().plusMinutes(10);
        } else if ("EASY".equals(result)) {
            ease = ease.add(BigDecimal.valueOf(0.15)).min(BigDecimal.valueOf(3.0));
            next = LocalDateTime.now().plusDays(4 + Math.min(count, 4));
        } else {
            next = LocalDateTime.now().plusDays(1 + Math.min(count / 2, 3));
        }
        knowledgeMapper.updateFlashcardReview(id, ease.setScale(2, RoundingMode.HALF_UP), next, 1);
        return knowledgeMapper.findFlashcard(id);
    }

    public Map<String, Object> graph(String subject) {
        Long userId = SecurityUtils.userId();
        List<KgNode> nodes = knowledgeMapper.listNodes(userId, subject);
        Set<Long> ids = new HashSet<>();
        nodes.forEach(n -> ids.add(n.getId()));
        List<KgEdge> edges = knowledgeMapper.listEdges(userId).stream()
                .filter(e -> ids.contains(e.getSourceId()) && ids.contains(e.getTargetId())).toList();
        List<String> subjects = knowledgeMapper.listNodes(userId, null).stream()
                .map(KgNode::getSubject).distinct().toList();
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("nodes", nodes);
        map.put("edges", edges);
        map.put("subjects", subjects);
        return map;
    }

    public List<Map<String, Object>> tree() {
        Long userId = SecurityUtils.userId();
        List<KgNode> nodes = knowledgeMapper.listNodes(userId, null);
        List<KgEdge> edges = knowledgeMapper.listEdges(userId);
        Map<Long, KgNode> nodeMap = new HashMap<>();
        nodes.forEach(n -> nodeMap.put(n.getId(), n));
        Map<String, List<KgNode>> bySubject = new LinkedHashMap<>();
        for (KgNode n : nodes) {
            bySubject.computeIfAbsent(n.getSubject(), k -> new ArrayList<>()).add(n);
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, List<KgNode>> entry : bySubject.entrySet()) {
            Set<Long> ids = new HashSet<>();
            entry.getValue().forEach(n -> ids.add(n.getId()));
            List<KgEdge> subEdges = edges.stream().filter(e -> ids.contains(e.getSourceId()) && ids.contains(e.getTargetId())).toList();
            Map<String, Object> group = new LinkedHashMap<>();
            group.put("subject", entry.getKey());
            group.put("nodes", entry.getValue());
            group.put("edges", subEdges);
            result.add(group);
        }
        return result;
    }

    /**
     * 资源生成完成后，在后台抽取概念并合并到用户知识图谱。失败不影响资源本身。
     */
    public void updateGraphFromResource(Long userId, String subject, String knowledgePoint, String title, String content) {
        String prompt = "课程：" + subject + "\n知识点：" + knowledgePoint + "\n资源标题：" + title
                + "\n内容摘要：" + (content == null ? "" : content.substring(0, Math.min(content.length(), 900)))
                + "\n请抽取概念并给出关系。";
        long start = System.currentTimeMillis();
        try {
            AiClient.AiResult result = aiClient.chat("graph", GRAPH_SYSTEM, prompt, true);
            usageService.record(userId, "graph", result, start, true);
            JsonNode root = objectMapper.readTree(stripFence(result.content()));
            Map<String, Long> nameToId = new LinkedHashMap<>();
            for (JsonNode n : root.path("nodes")) {
                String name = n.path("name").asText("").trim();
                if (name.isBlank()) continue;
                String desc = n.path("description").asText("");
                KgNode existing = knowledgeMapper.findNodeByName(userId, subject, name);
                if (existing == null) {
                    KgNode node = new KgNode();
                    node.setUserId(userId);
                    node.setSubject(subject);
                    node.setName(name);
                    node.setDescription(desc);
                    node.setMastery(name.equals(knowledgePoint) ? 40 : 0);
                    knowledgeMapper.insertNode(node);
                    nameToId.put(name, node.getId());
                } else {
                    existing.setDescription(desc.isBlank() ? existing.getDescription() : desc);
                    knowledgeMapper.updateNode(existing);
                    nameToId.put(name, existing.getId());
                }
            }
            for (JsonNode e : root.path("edges")) {
                String source = e.path("source").asText("").trim();
                String target = e.path("target").asText("").trim();
                Long s = nameToId.get(source);
                Long t = nameToId.get(target);
                if (s == null || t == null || s.equals(t)) continue;
                KgEdge edge = new KgEdge();
                edge.setUserId(userId);
                edge.setSourceId(s);
                edge.setTargetId(t);
                String relation = e.path("relation").asText("包含");
                edge.setRelation(relation.isBlank() ? "包含" : relation);
                edge.setWeight(1);
                knowledgeMapper.insertEdgeIgnore(edge);
            }
            if (knowledgePoint != null && !knowledgePoint.isBlank()) {
                knowledgeMapper.updateNodeMastery(userId, knowledgePoint, 45);
            }
        } catch (Exception e) {
            usageService.record(userId, "graph", null, start, false);
            // 图谱更新是辅助流程，失败不阻断资源生成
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
}