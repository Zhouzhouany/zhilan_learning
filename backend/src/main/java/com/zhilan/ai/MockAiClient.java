package com.zhilan.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Service
@ConditionalOnProperty(name = "ai.mock-enabled", havingValue = "true")
public class MockAiClient implements AiClient {
    private final ObjectMapper objectMapper;

    public MockAiClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public AiResult chat(String scene, String system, String user, boolean jsonMode) {
        String content = build(scene == null ? "" : scene, user == null ? "" : user);
        return new AiResult(content, estimate(system + user), estimate(content));
    }

    @Override
    public AiResult stream(String scene, String system, String user, Consumer<String> onDelta) {
        String content = tutorText(user == null ? "" : user);
        for (int i = 0; i < content.length(); i += 18) {
            String part = content.substring(i, Math.min(content.length(), i + 18));
            onDelta.accept(part);
            try {
                Thread.sleep(18);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        return new AiResult(content, estimate(system + user), estimate(content));
    }

    private String build(String scene, String user) {
        try {
            if ("planner".equals(scene)) {
                return json(planner(user));
            }
            if (scene.startsWith("resource:")) {
                String type = scene.substring("resource:".length());
                return json(resource(type, user));
            }
            if ("profile".equals(scene)) {
                return json(profile(user));
            }
            if ("reviewer".equals(scene)) {
                return json(Map.of("pass", true, "issues", List.of(), "comment", "结构完整，示例与易错点清楚，可以发布。"));
            }
            if ("graph".equals(scene)) {
                return json(graph(user));
            }
            if ("explain".equals(scene) || "tutor".equals(scene)) {
                return tutorText(user);
            }
            return "这是本地演示模式下生成的内容。配置 DEEPSEEK_API_KEY 并关闭 mock 后，将调用真实 DeepSeek 模型。";
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Mock AI JSON 序列化失败", e);
        }
    }

    private Map<String, Object> planner(String user) {
        String subject = pick(user, "课程：", "数据结构与算法");
        String goal = pick(user, "目标：", "掌握课程核心知识点并完成练习");
        List<Map<String, Object>> modules = new ArrayList<>();
        modules.add(module("核心概念与术语", "先建立整体框架，弄清定义、性质与适用条件。", 90,
                List.of("阅读核心概念讲义", "画出本章知识脉络", "完成基础概念自测")));
        modules.add(module("关键过程与推导", "围绕课程中的过程性知识，逐步理解每一步为什么这样做。", 120,
                List.of("观看或阅读过程讲解", "手写一遍关键步骤", "对比不同方法的复杂度")));
        modules.add(module("代码与典型应用", "把概念落到可运行代码或典型场景，关注边界条件。", 120,
                List.of("阅读示例代码", "自己改写一个测试用例", "整理常见错误")));
        modules.add(module("综合练习与复盘", "用分层练习检查掌握情况，把错题转成复习卡片。", 90,
                List.of("完成分层练习", "复盘错题原因", "用闪卡回顾薄弱点")));
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("title", subject + "学习计划");
        map.put("subject", subject);
        map.put("goal", goal);
        map.put("dailyMinutes", 60);
        map.put("modules", modules);
        return map;
    }

    private Map<String, Object> module(String title, String desc, int minutes, List<String> tasks) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("title", title);
        m.put("description", desc);
        m.put("estimatedMinutes", minutes);
        m.put("tasks", tasks.stream().map(t -> Map.of("title", t, "type", "STUDY")).toList());
        return m;
    }

    private Map<String, Object> resource(String type, String user) {
        String course = pick(user, "课程：", "数据结构与算法");
        String kp = pick(user, "知识点：", "课程核心知识点");
        Map<String, Object> map = new LinkedHashMap<>();
        String summary = "本地演示内容：" + course + " · " + kp;
        map.put("title", kp);
        map.put("summary", summary);
        switch (type) {
            case "ARTICLE" -> {
                map.put("contentMd", article(course, kp));
                map.put("outline", List.of("概念与直觉", "关键过程", "示例与代码", "复杂度与易错点", "自测"));
                map.put("takeaways", List.of("先理解过程再记结论", "代码要关注边界与状态变化", "用一道自测题检查是否真正掌握"));
            }
            case "QUIZ" -> map.put("questions", List.of(
                    Map.of("type", "SINGLE", "stem", "关于「" + kp + "」的学习方法，下列说法更合理的是？",
                            "options", List.of("A. 先理解过程与适用条件，再用例子检验", "B. 只背结论，不需要推导", "C. 只看代码，不关心边界", "D. 跳过定义直接做综合题"),
                            "answer", "A", "analysis", "理解概念的过程与适用条件，再通过例子和边界检验，能迁移到新问题。",
                            "difficulty", "EASY", "knowledgePoint", kp),
                    Map.of("type", "TRUE_FALSE", "stem", "学习「" + kp + "」时，只要记住最终结论，不需要关注适用条件。",
                            "options", List.of("T. 正确", "F. 错误"), "answer", "F",
                            "analysis", "任何算法或结论都有适用条件，忽略条件容易在变式题中出错。",
                            "difficulty", "EASY", "knowledgePoint", kp),
                    Map.of("type", "SHORT", "stem", "请用自己的话概括「" + kp + "」的核心思想或执行过程。",
                            "answer", "核心思想|执行过程|适用条件", "analysis", "回答中应包含核心思想、关键步骤或适用条件中的至少一个要点。",
                            "difficulty", "MEDIUM", "knowledgePoint", kp)));
            case "MINDMAP" -> map.put("mermaid", "graph TD\nA[" + kp + "] --> B[概念与定义]\nA --> C[关键过程]\nA --> D[代码实现]\nA --> E[复杂度与易错点]\nC --> C1[第一步]\nC --> C2[第二步]");
            case "ANIMATION" -> map.put("html", animationHtml(kp));
            case "PODCAST" -> {
                map.put("durationMinutes", 4);
                map.put("sections", List.of(
                        Map.of("title", "开场", "content", "今天用四分钟把「" + kp + "」的核心思路梳理清楚，先建立一个直观印象。"),
                        Map.of("title", "过程拆解", "content", "我们把它拆成三个问题：它要解决什么问题、每一步在维护什么不变量、边界情况怎么处理。"),
                        Map.of("title", "收束", "content", "最后回到一道典型题，检查你是否能独立说出完整过程，并留意最容易写错的那一步。")));
            }
            case "VIDEO_COURSE" -> map.put("summary", "来自 B 站的「" + kp + "」相关视频课程。");
            case "FLASHCARD" -> map.put("cards", List.of(
                    Map.of("front", "「" + kp + "」主要解决什么问题？", "back", "结合课程目标，说明它的输入、输出与典型使用场景。", "knowledgePoint", kp),
                    Map.of("front", "学习「" + kp + "」最容易忽略的边界是什么？", "back", "空输入、单元素、极端规模以及循环终止条件。", "knowledgePoint", kp),
                    Map.of("front", "如何检验自己真正掌握了「" + kp + "」？", "back", "能不看资料讲清过程，并手写一个正确例子、分析其复杂度。", "knowledgePoint", kp)));
            default -> map.put("content", "暂不支持的资源类型");
        }
        return map;
    }

    private String article(String course, String kp) {
        return "## 一、概念与直觉\n\n「" + kp + "」属于 **" + course + "** 的核心内容。先不要急着背结论，先回答两个问题：它要解决什么问题？输入和输出分别是什么？\n\n> 本地演示模式：以下为结构化示例讲义，配置 DeepSeek Key 后会由模型结合你的画像与课程要求生成。\n\n## 二、关键过程\n\n1. 明确初始状态，以及每一步需要维护的不变量。\n2. 按顺序执行核心步骤，观察数据或指针如何变化。\n3. 处理终止条件，并检查空输入、单元素和边界下标。\n\n## 三、示例与代码\n\n```java\n// 用一个小例子验证过程\npublic int solve(int[] data) {\n    if (data == null || data.length == 0) return 0;\n    int state = 0;\n    for (int value : data) {\n        // 在这里写出「" + kp + "」的状态转移\n        state += value;\n    }\n    return state;\n}\n```\n\n## 四、复杂度与易错点\n\n- 先数清楚循环次数与每次操作的代价，再给出时间复杂度。\n- 易错点一：只处理一般情况，忽略空输入或单元素。\n- 易错点二：把“过程顺序”和“最终结论”混在一起记。\n\n## 五、自测\n\n请合上讲义，用自己的话复述「" + kp + "」的执行过程，并举一个反例说明忽略边界会发生什么。";
    }

    private String animationHtml(String kp) {
        return """
                <!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><style>
                *{box-sizing:border-box}
                body{margin:0;padding:22px 20px;font-family:system-ui,-apple-system,"Microsoft YaHei",sans-serif;background:#f5f2ea;color:#1d2822}
                .wrap{max-width:760px;margin:0 auto}
                .tag{display:inline-block;font-size:12px;font-weight:600;color:#245b49;background:#e3efe9;border-radius:6px;padding:3px 8px;margin-bottom:10px}
                h1{font-size:21px;line-height:1.45;margin:0 0 8px}
                .sub{margin:0 0 16px;color:#5d6c63;font-size:13.5px;line-height:1.7;min-height:23px}
                .steps{display:grid;grid-template-columns:repeat(3,1fr);gap:12px;margin-bottom:16px}
                .step{border:1px solid #dfe6df;background:#fffdf8;border-radius:12px;padding:15px 14px;transition:all .35s ease}
                .step .num{width:28px;height:28px;border-radius:50%;background:#e3efe9;color:#245b49;display:flex;align-items:center;justify-content:center;font-weight:700;font-size:13px;margin-bottom:10px;transition:all .35s ease}
                .step h3{font-size:14.5px;margin:0 0 6px}
                .step p{font-size:12.5px;line-height:1.65;color:#5d6c63;margin:0}
                .step.on{border-color:#245b49;background:#eef6f1;transform:translateY(-3px);box-shadow:0 8px 20px rgba(36,91,73,.12)}
                .step.on .num{background:#245b49;color:#fff}
                .bar{height:6px;background:#e4e9e2;border-radius:5px;overflow:hidden;margin-bottom:14px}
                .bar i{display:block;height:100%;width:33.33%;background:#245b49;border-radius:5px;transition:width .35s ease}
                .controls{display:flex;gap:8px;align-items:center;flex-wrap:wrap}
                button{border:0;border-radius:8px;padding:9px 16px;font-size:13px;cursor:pointer;background:#245b49;color:#fff;font-weight:600}
                button.ghost{background:#fffdf8;color:#245b49;border:1px solid #cddbd1}
                .hint{font-size:12px;color:#7b8b82;margin-left:4px}
                @media(max-width:560px){.steps{grid-template-columns:1fr}.step{padding:12px}.step.on{transform:none}}
                </style></head><body><div class="wrap">
                <span class="tag">教学动画 · 本地演示</span>
                <h1>__KP__</h1>
                <p class="sub" id="desc">观察每一步的状态变化，动画会自动推进，也可以手动切换。</p>
                <div class="steps">
                <div class="step"><div class="num">1</div><h3>明确初始状态</h3><p>先确认输入与初始条件，以及每一步需要维护的不变量。</p></div>
                <div class="step"><div class="num">2</div><h3>执行核心步骤</h3><p>按规则逐步推进，留意数据、指针或状态在每一步的变化。</p></div>
                <div class="step"><div class="num">3</div><h3>检查边界输出</h3><p>处理终止条件与空输入、单元素等边界情况，得到最终结果。</p></div>
                </div>
                <div class="bar"><i id="bar"></i></div>
                <div class="controls"><button id="nextBtn">下一步</button><button id="prevBtn" class="ghost">上一步</button><span class="hint" id="count">1 / 3</span></div>
                </div><script>
                (function(){
                  var i = 0, total = 3;
                  var descs = ['先确认输入与初始状态，明确每一步要维护的不变量。','执行核心步骤，观察数据、指针或状态如何逐步变化。','检查终止条件与边界情况，得到最终输出。'];
                  var steps = document.querySelectorAll('.step');
                  function render(){
                    for (var j = 0; j < total; j++) steps[j].classList.toggle('on', j === i);
                    document.getElementById('bar').style.width = ((i + 1) / total * 100) + '%';
                    document.getElementById('desc').textContent = descs[i];
                    document.getElementById('count').textContent = (i + 1) + ' / ' + total;
                  }
                  function go(step){ i = (step + total) % total; render(); }
                  document.getElementById('nextBtn').onclick = function(){ go(i + 1); };
                  document.getElementById('prevBtn').onclick = function(){ go(i - 1); };
                  setInterval(function(){ go(i + 1); }, 3200);
                  render();
                })();
                </script></body></html>
                """.replace("__KP__", kp);
    }

    private Map<String, Object> profile(String user) {
        String focus = pick(user, "意向课程：", "数据结构与算法");
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("major", "计算机科学与技术");
        map.put("foundation", "具备编程基础，能理解基本流程，但复杂过程需要图示与代码对照。");
        map.put("goal", "系统掌握课程核心知识，能独立完成综合练习并分析复杂度。");
        map.put("learningStyle", "图示加代码对照，先理解过程再练习");
        map.put("weakPoints", List.of("边界条件", "复杂度分析", "过程推导"));
        map.put("strengths", List.of("学习目标明确", "愿意按步骤练习"));
        map.put("dailyMinutes", 60);
        map.put("courseFocus", focus);
        return map;
    }

    private Map<String, Object> graph(String user) {
        String kp = pick(user, "知识点：", "核心知识点");
        String subject = pick(user, "课程：", "数据结构与算法");
        List<Map<String, Object>> nodes = List.of(
                Map.of("name", kp, "description", subject + "中的知识点，结合资源学习后加入图谱。"),
                Map.of("name", kp + "的概念与条件", "description", "明确定义、输入输出与适用条件。"),
                Map.of("name", kp + "的过程与步骤", "description", "能按顺序复述关键过程。"),
                Map.of("name", kp + "的复杂度与易错点", "description", "复杂度分析与常见错误。"));
        List<Map<String, Object>> edges = List.of(
                Map.of("source", kp, "target", kp + "的概念与条件", "relation", "包含"),
                Map.of("source", kp, "target", kp + "的过程与步骤", "relation", "包含"),
                Map.of("source", kp, "target", kp + "的复杂度与易错点", "relation", "包含"));
        return Map.of("nodes", nodes, "edges", edges);
    }

    private String tutorText(String user) {
        String kp = pick(user, "知识点：", "");
        String quote = user.length() > 180 ? user.substring(user.length() - 180) : user;
        if (!kp.isBlank()) {
            return "关于「" + kp + "」，可以按三步理解：\n\n1. **先看目标**：明确输入、输出和适用条件。\n2. **再看过程**：画出每一步状态变化，重点检查循环条件与边界。\n3. **最后验证**：用最小样例和极端样例各走一遍，再分析复杂度。\n\n本地演示模式：当前未调用真实 DeepSeek。根据你刚才的问题“" + quote.replace("\n", " ") + "”，建议先复述过程，再做一道变式题巩固。";
        }
        return "可以这样分析你刚才的问题：\n\n1. **明确题意**：先写出已知条件与所求目标，避免把结论和过程混在一起。\n2. **拆成步骤**：把过程拆成 2–3 个状态，逐个检查每一步是否保持不变量。\n3. **用例子验证**：准备一个普通样例、一个边界样例，对比执行过程。\n\n本地演示模式：当前未调用真实 DeepSeek。你问的是“" + quote.replace("\n", " ") + "”，建议结合当前课程讲义，把关键步骤手写一遍，再让我针对错因出题。";
    }

    private String pick(String text, String label, String fallback) {
        int start = text.indexOf(label);
        if (start < 0) {
            return fallback;
        }
        start += label.length();
        int end = text.indexOf('\n', start);
        String value = (end < 0 ? text.substring(start) : text.substring(start, end)).trim();
        return value.isBlank() ? fallback : value.length() > 80 ? value.substring(0, 80) : value;
    }

    private String json(Object value) throws JsonProcessingException {
        return objectMapper.writeValueAsString(value);
    }

    private int estimate(String text) {
        if (text == null) {
            return 0;
        }
        return Math.max(1, (int) Math.ceil(text.length() / 2.0));
    }
}