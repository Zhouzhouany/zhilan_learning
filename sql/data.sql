-- 知澜智学 初始化演示数据
USE zhilan_learning;
SET NAMES utf8mb4;

-- 账号：admin / admin123，student / student123
INSERT INTO sys_user (id, username, password_hash, nickname, email, role, status) VALUES
(1, 'admin', '$2a$10$/3.hQCJHWH1PZhcKOqpnHuJXzr0CmZafWWlnlN0t5uSIB2U22y7.6', '系统管理员', 'admin@zhilan.local', 'ADMIN', 1),
(2, 'student', '$2a$10$BYxB3zLLbqdRUfzxQo96R.bffy2ZArIew4R2nv9XxHTCpdfnt58Xy', '林知远', 'student@zhilan.local', 'USER', 1);

INSERT INTO user_profile (user_id, major, foundation, goal, learning_style, weak_points, strengths, daily_minutes, course_focus) VALUES
(1, '计算机科学与技术', '课程平台管理者', '维护课程知识库与教学资源', '数据与流程优先', '["并发调优"]', '["系统设计","数据库"]', 60, '数据结构与算法'),
(2, '计算机科学与技术', '学过 C 语言与 Java 基础，能看懂递归但独立分析复杂度不熟练', '四周内系统掌握数据结构核心章节，能独立完成树、图与查找排序题', '图示加代码对照，先理解过程再刷题', '["递归边界","非递归遍历","图的最短路径","时间复杂度分析"]', '["Java 语法","数组与链表","学习节奏稳定"]', 75, '数据结构与算法');

INSERT INTO study_plan (id, user_id, title, subject, goal, deadline, daily_minutes, status, progress) VALUES
(1, 2, '数据结构期末冲刺', '数据结构与算法', '掌握线性表、树、图、查找与排序的核心概念，能独立分析常见算法复杂度并完成综合题。', DATE_ADD(CURDATE(), INTERVAL 27 DAY), 75, 'ACTIVE', 30);

INSERT INTO plan_module (id, plan_id, title, description, sort_order, estimated_minutes, status, mastery) VALUES
(1, 1, '线性表、栈与队列', '顺序表、链表、栈与队列的基本操作与典型应用。', 1, 180, 'DONE', 82),
(2, 1, '树与二叉树', '树的术语、二叉树性质、三种遍历、线索二叉树与哈夫曼树。', 2, 240, 'DOING', 45),
(3, 1, '图', '图的存储、深度与广度优先遍历、最小生成树与最短路径。', 3, 220, 'TODO', 0),
(4, 1, '查找与排序', '二分查找、二叉排序树、哈希表及常见排序算法的复杂度。', 4, 200, 'TODO', 0);

INSERT INTO plan_task (id, module_id, title, type, status, due_date, resource_id, sort_order) VALUES
(1, 1, '整理顺序表与链表的差异', 'STUDY', 'DONE', CURDATE(), NULL, 1),
(2, 1, '完成栈与队列应用练习', 'QUIZ', 'DONE', CURDATE(), NULL, 2),
(3, 2, '理解树的基本术语与二叉树性质', 'STUDY', 'DONE', CURDATE(), NULL, 1),
(4, 2, '掌握二叉树三种遍历', 'STUDY', 'DOING', DATE_ADD(CURDATE(), INTERVAL 1 DAY), 1, 2),
(5, 2, '完成树与二叉树随堂测验', 'QUIZ', 'TODO', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 2, 3),
(6, 2, '绘制树与二叉树思维导图', 'MINDMAP', 'TODO', DATE_ADD(CURDATE(), INTERVAL 2 DAY), 3, 4),
(7, 3, '图的存储与 BFS/DFS', 'STUDY', 'TODO', DATE_ADD(CURDATE(), INTERVAL 5 DAY), NULL, 1),
(8, 3, '最短路径算法对比', 'QUIZ', 'TODO', DATE_ADD(CURDATE(), INTERVAL 6 DAY), NULL, 2),
(9, 4, '排序算法复杂度对照表', 'STUDY', 'TODO', DATE_ADD(CURDATE(), INTERVAL 8 DAY), NULL, 1),
(10, 4, '查找与排序综合练习', 'QUIZ', 'TODO', DATE_ADD(CURDATE(), INTERVAL 9 DAY), NULL, 2);

INSERT INTO learning_resource (id, user_id, plan_id, module_id, type, title, summary, course, knowledge_point, content_md, content_json, status) VALUES
(1, 2, 1, 2, 'ARTICLE', '二叉树遍历：从递归到非递归', '从“根、左、右的访问顺序”出发，理解先序、中序、后序遍历的递归定义，并掌握用显式栈把递归改写成迭代的方法。', '数据结构与算法', '二叉树遍历',
'## 一、先抓住一个不变量\n\n三种遍历走过的路径完全相同，区别只在**什么时候访问根结点**。把每个结点看成一个小任务：先处理根（访问），再处理左子树，最后处理右子树。\n\n| 遍历 | 访问顺序 | 一个直观记法 |\n|---|---|---|\n| 先序 | 根 → 左 → 右 | 进入子树就先记录 |\n| 中序 | 左 → 根 → 右 | 从左子树回来再记录 |\n| 后序 | 左 → 右 → 根 | 两棵子树都处理完才记录 |\n\n## 二、递归写法\n\n```java\nvoid inorder(TreeNode root, List<Integer> ans) {\n    if (root == null) return;\n    inorder(root.left, ans);\n    ans.add(root.val);\n    inorder(root.right, ans);\n}\n```\n\n递归的边界是 `root == null`。先序与后序只需要调整 `ans.add` 的位置，不要把递归调用顺序和访问顺序混在一起记。\n\n## 三、非递归中序遍历\n\n用栈模拟“一直向左走，走到空就回退”的过程：\n\n```java\nList<Integer> inorder(TreeNode root) {\n    List<Integer> ans = new ArrayList<>();\n    Deque<TreeNode> stack = new ArrayDeque<>();\n    TreeNode cur = root;\n    while (cur != null || !stack.isEmpty()) {\n        while (cur != null) {\n            stack.push(cur);\n            cur = cur.left;\n        }\n        cur = stack.pop();\n        ans.add(cur.val);\n        cur = cur.right;\n    }\n    return ans;\n}\n```\n\n## 四、复杂度与易错点\n\n- 每个结点恰好入栈、出栈一次，时间复杂度 `O(n)`；栈深最大为树高，空间复杂度 `O(h)`。\n- 易错点一：循环条件漏掉 `!stack.isEmpty()`，右子树处理完后会提前结束。\n- 易错点二：把 `cur = cur.right` 写成 `cur = stack.peek().right`，导致重复入栈。\n- 后序遍历的非递归写法需要记录上一个访问结点，用来判断右子树是否已经处理完。\n\n## 五、自测\n\n给定二叉树根结点为 1，左孩子为 2，右孩子为 3，2 的右孩子为 4。请分别写出先序、中序、后序遍历序列，并说明中序遍历的栈最多同时存放几个结点。',
'{"outline":["三种遍历的不变量","递归写法","非递归中序遍历","复杂度与易错点","自测"],"takeaways":["遍历路径相同，访问根的时机不同","非递归中序：一路向左入栈，出栈后转向右子树","时间复杂度 O(n)，空间复杂度 O(h)"]}', 'READY'),
(2, 2, 1, 2, 'QUIZ', '树与二叉树随堂测验', '覆盖树的基本性质、三种遍历序列与完全二叉树结点编号，共 4 题。', '数据结构与算法', '树与二叉树', NULL, '{"passScore":60}', 'READY'),
(3, 2, 1, 2, 'MINDMAP', '树与二叉树知识脉络', '用一张图串起树的术语、二叉树性质、遍历、线索二叉树与哈夫曼树。', '数据结构与算法', '树与二叉树', NULL, '{"mermaid":"graph TD\\nA[树与二叉树] --> B[基本术语]\\nA --> C[二叉树性质]\\nA --> D[遍历]\\nD --> D1[先序]\\nD --> D2[中序]\\nD --> D3[后序]\\nD --> D4[层序]\\nA --> E[线索二叉树]\\nA --> F[哈夫曼树]\\nC --> C1[第 i 层最多 2^(i-1) 个结点]\\nC --> C2[n 个结点的完全二叉树深度]"}', 'READY'),
(4, 2, 1, 2, 'FLASHCARD', '树与二叉树记忆卡', '5 张高频概念卡，适合课前回忆与错题复盘。', '数据结构与算法', '树与二叉树', NULL, '{}', 'READY');

INSERT INTO quiz_question (id, resource_id, type, stem, options_json, answer, analysis, difficulty, knowledge_point, sort_order) VALUES
(1, 2, 'SINGLE', '对一棵二叉树进行中序遍历，得到的序列是 2, 1, 4, 3，且结点 1 是根结点、2 是其左孩子。下列结构正确的是哪一项？', '["A. 1 的左孩子为 2，右孩子为 3，3 的左孩子为 4","B. 1 的左孩子为 2，右孩子为 4，4 的右孩子为 3","C. 1 的左孩子为 3，右孩子为 4，2 是 3 的左孩子","D. 1 的左孩子为 4，右孩子为 2，3 是 2 的右孩子"]', 'A', '中序遍历顺序为左—根—右。2 是 1 的左孩子且先被访问；1 访问后进入右子树，先访问 4 再访问 3，因此 4 是 3 的左孩子，1 的右孩子为 3。', 'MEDIUM', '二叉树遍历', 1),
(2, 2, 'SINGLE', '一棵有 100 个结点的完全二叉树，按层序从 1 开始编号，编号为 49 的结点的左孩子编号是多少？', '["A. 97","B. 98","C. 99","D. 不存在左孩子"]', 'B', '完全二叉树中编号为 i 的结点，若左孩子存在，其编号为 2i。2 × 49 = 98，且 98 ≤ 100，因此左孩子编号为 98。', 'EASY', '完全二叉树性质', 2),
(3, 2, 'TRUE_FALSE', '在二叉树的先序遍历序列中，任意一个结点总排在它的所有后代结点之前。', '["T. 正确","F. 错误"]', 'T', '先序遍历先访问根，再递归访问左、右子树，因此祖先一定在后代之前出现。', 'EASY', '先序遍历', 3),
(4, 2, 'SHORT', '有 n 个结点的二叉树使用二叉链表存储，共有多少个空指针域？请写出表达式。', NULL, 'n+1', '每个结点有两个指针域，共 2n 个；除根结点外每个结点恰有一条来自父结点的指针，共 n-1 个非空指针域，所以空指针域为 2n-(n-1)=n+1。', 'MEDIUM', '二叉链表', 4);

INSERT INTO study_record (user_id, resource_id, plan_id, action, duration_seconds, score, created_at) VALUES
(2, 1, 1, 'READ', 1500, NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, NULL, 1, 'TASK', 900, NULL, DATE_SUB(NOW(), INTERVAL 4 DAY)),
(2, 2, 1, 'QUIZ', 720, 75, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 1, 1, 'READ', 1260, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 3, 1, 'READ', 600, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 1, 1, 'READ', 480, NULL, NOW());

INSERT INTO resource_progress (user_id, resource_id, progress, duration_seconds, completed, last_viewed_at) VALUES
(2, 1, 100, 3240, 1, NOW()),
(2, 2, 100, 720, 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 3, 40, 600, 0, DATE_SUB(NOW(), INTERVAL 1 DAY));

INSERT INTO quiz_attempt (user_id, resource_id, score, answers_json, wrong_count, created_at) VALUES
(2, 2, 75, '[{"questionId":1,"answer":"A","correct":true},{"questionId":2,"answer":"B","correct":true},{"questionId":3,"answer":"T","correct":true},{"questionId":4,"answer":"n","correct":false}]', 1, DATE_SUB(NOW(), INTERVAL 2 DAY));

INSERT INTO wrong_question (id, user_id, question_id, wrong_answer, review_count, mastered, last_review_at, created_at) VALUES
(1, 2, 4, 'n', 1, 0, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY));

INSERT INTO note (id, user_id, plan_id, resource_id, title, content, tags) VALUES
(1, 2, 1, 1, '非递归中序的两个关键点', '1. 外层循环要同时判断 cur 不为空和栈不为空。\n2. 出栈访问后，一定要转向右子树 cur = cur.right。', '二叉树,遍历,栈');

INSERT INTO flashcard (id, user_id, resource_id, front, back, knowledge_point, ease, review_count, next_review_at) VALUES
(1, 2, 4, 'n 个结点的二叉树有多少个空指针域？', 'n + 1 个。2n 个指针域减去 n-1 条非空指针。', '二叉链表', 2.50, 1, NOW()),
(2, 2, 4, '中序遍历的访问顺序是什么？', '左子树 → 根结点 → 右子树。', '二叉树遍历', 2.30, 0, NOW()),
(3, 2, 4, '非递归中序遍历的空间复杂度是多少？', 'O(h)，h 为树的高度，最坏 O(n)。', '复杂度分析', 2.50, 0, NOW()),
(4, 2, 4, '先序遍历的第一个结点有什么特点？', '整棵二叉树的根结点。', '先序遍历', 2.50, 0, DATE_ADD(NOW(), INTERVAL 1 DAY)),
(5, 2, 4, '哈夫曼树的带权路径长度如何计算？', '所有叶子结点的权值乘以其到根结点的路径长度，再求和。', '哈夫曼树', 2.50, 0, DATE_ADD(NOW(), INTERVAL 2 DAY));

INSERT INTO kg_node (id, user_id, subject, name, description, mastery) VALUES
(1, 2, '数据结构与算法', '线性表', '顺序存储与链式存储，以及插入、删除、查找操作。', 85),
(2, 2, '数据结构与算法', '栈与队列', '受限的线性表，用于括号匹配、表达式求值与广度优先搜索。', 78),
(3, 2, '数据结构与算法', '树与二叉树', '树的术语、二叉树性质与存储结构。', 55),
(4, 2, '数据结构与算法', '二叉树遍历', '先序、中序、后序与层序遍历，以及递归到非递归的改写。', 40),
(5, 2, '数据结构与算法', '哈夫曼树', '带权路径长度最短的二叉树，用于前缀编码。', 10),
(6, 2, '数据结构与算法', '图', '图的存储、遍历、最小生成树与最短路径。', 0),
(7, 2, '数据结构与算法', '查找与排序', '二分查找、哈希表与常见排序算法的复杂度。', 0),
(8, 2, '计算机网络', 'HTTP 与 HTTPS', '请求响应模型、状态码、TLS 握手与握手开销。', 35),
(9, 2, '计算机网络', 'TCP', '可靠传输、流量控制、拥塞控制与连接管理。', 30),
(10, 2, '计算机网络', 'DNS', '域名解析流程与缓存机制。', 15);

INSERT INTO kg_edge (user_id, source_id, target_id, relation, weight) VALUES
(2, 1, 2, '包含', 2),
(2, 2, 3, '先修', 3),
(2, 3, 4, '包含', 3),
(2, 3, 5, '包含', 2),
(2, 2, 6, '先修', 2),
(2, 2, 7, '先修', 2),
(2, 4, 5, '相关', 1),
(2, 8, 9, '依赖', 2),
(2, 8, 10, '依赖', 1);

INSERT INTO kb_document (id, title, filename, file_type, size, status, chunk_count, uploaded_by) VALUES
(1, '数据结构重点整理', '数据结构重点整理.md', 'MD', 1860, 'READY', 3, 1);

INSERT INTO kb_chunk (id, document_id, chunk_index, content, token_count) VALUES
(1, 1, 0, '二叉树的中序遍历按照“左子树、根结点、右子树”的顺序访问每个结点。递归实现时，访问根结点的语句位于两次递归调用之间。', 48),
(2, 1, 1, '非递归中序遍历使用显式栈模拟递归：从当前结点出发，不断将结点压栈并转向左孩子；左孩子为空时弹出栈顶并访问，然后转向该结点的右孩子。每个结点入栈、出栈各一次，时间复杂度为 O(n)，空间复杂度为 O(h)。', 88),
(3, 1, 2, 'B+ 树是一种多路平衡查找树，所有关键字都存储在叶子结点中，叶子结点之间通过指针相连，适合数据库索引的范围查询和顺序扫描。', 58);

INSERT INTO ai_conversation (id, user_id, plan_id, title) VALUES
(1, 2, 1, '二叉树遍历怎么理解');

INSERT INTO ai_message (conversation_id, role, content, agent_stage, token_count) VALUES
(1, 'user', '我总是记不住先序、中序、后序，有没有一个统一的看法？', NULL, 0),
(1, 'assistant', '把三种遍历看成走过的路线完全相同，区别只在“什么时候记录根结点”：先序是进入子树就记录根，中序是从左子树回来再记录根，后序是左右子树都走完再记录根。你可以结合当前讲义里的图示，先写出递归边界，再只移动 `ans.add(root.val)` 的位置。', 'tutor', 0);

INSERT INTO sys_log (user_id, module, action, detail, ip) VALUES
(1, 'SYSTEM', 'INIT', '初始化课程知识库与演示数据', '127.0.0.1'),
(2, 'AUTH', 'LOGIN', '登录系统', '127.0.0.1');