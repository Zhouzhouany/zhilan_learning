# 知澜智学 · 计算机课程个性化学习系统

面向计算机类课程的个性化学习系统：对话式学习画像、AI 学习计划、6 类多模态学习资源、B 站视频导览、课程知识库 RAG 助手、知识图谱 / 知识树 / 笔记 / 闪卡、错题复盘、学习分析与管理员后台。

技术栈：**Vue 3 + TypeScript + Vite + Pinia + ECharts + Mermaid** / **Spring Boot 3 + Spring MVC + MyBatis XML + MySQL 8** / **DeepSeek API**。

> 仓库地址：https://github.com/Zhouzhouany/zhilan_learning

## 目录结构

```
zhilan_learning/
├─ backend/                 Spring Boot 后端（端口 8080）
│  └─ src/main/
│     ├─ java/com/zhilan/   controller / service / mapper / ai / security / config ...
│     └─ resources/
│        ├─ mapper/*.xml    MyBatis XML
│        ├─ application.yml
│        └─ application-local.example.yml
├─ frontend/                Vue 3 前端（端口 5173，/api 代理到 8080）
│  └─ src/views/            14 个页面（登录、工作台、计划、资源、助手、知识、分析等）
├─ sql/
│  ├─ schema.sql            建库建表（22 张表）
│  └─ data.sql              演示数据（课程、计划、资源、图谱、知识库）
├─ docs/
│  ├─ 创建计划.md           前期方案与页面设计
│  └─ screenshots/          系统页面截图
└─ scripts/                 辅助脚本
```

## 系统截图

| 登录 | 学习工作台 |
| --- | --- |
| ![登录](docs/screenshots/login.png) | ![学习工作台](docs/screenshots/workspace.png) |

| 视频导览 | AI 助手 |
| --- | --- |
| ![视频导览](docs/screenshots/video-guide.png) | ![AI 助手](docs/screenshots/assistant.png) |

| 知识图谱 | 学习分析 |
| --- | --- |
| ![知识图谱](docs/screenshots/knowledge-graph.png) | ![学习分析](docs/screenshots/analytics.png) |

## 快速启动

环境要求：JDK 21、Maven 3.9+、Node.js 20+、MySQL 8.0+。

### 1. 获取代码

```powershell
git clone https://github.com/Zhouzhouany/zhilan_learning.git
cd zhilan_learning
```

### 2. 初始化数据库

```powershell
mysql -uroot -p --default-character-set=utf8mb4 < sql\schema.sql
mysql -uroot -p --default-character-set=utf8mb4 < sql\data.sql
```

如果本机 MySQL 密码不是 `123456`，修改 `backend/src/main/resources/application-local.yml` 中的 `spring.datasource.password`。

### 3. 配置 DeepSeek API

`backend/src/main/resources/application-local.yml` 不在仓库中，首次拉取后从示例复制：

```powershell
Copy-Item backend\src\main\resources\application-local.example.yml backend\src\main\resources\application-local.yml
```

然后二选一：

- 直接把你的 Key 填到 `application-local.yml` 的 `ai.deepseek.api-key`；
- 或启动前设置环境变量（推荐，Key 不落盘）：

```powershell
$env:DEEPSEEK_API_KEY = "sk-你的key"
```

默认模型 `deepseek-chat`，可通过 `DEEPSEEK_MODEL` 覆盖。没有 Key 时可用演示模式查看全部界面与流程（使用 `MockAiClient`，非真实模型）：

```powershell
$env:AI_MOCK_ENABLED = "true"
```

### 4. 启动后端

```powershell
cd backend
mvn spring-boot:run
# 或已打包时：
java -jar target\zhilan-learning-backend-1.0.0.jar
```

健康检查：http://localhost:8080/api/health

### 5. 启动前端

```powershell
cd frontend
npm install
npm run dev
```

打开 http://localhost:5173 。

### 演示账号

| 角色 | 账号 | 密码 |
| --- | --- | --- |
| 管理员 | admin | admin123 |
| 学习者 | student | student123 |

登录页在开发模式下提供“填入演示账号”按钮。管理员登录后进入 `/admin`，学习者进入 `/workspace`。

## 功能概览

- **登录 / 注册**：低饱和雾青 + 暖杏网格背景，左品牌与三页签学习工作区预览轮播，右登录卡片；密码显隐、大写锁定提示、记住账号、行内校验、错误提示。
- **学习工作台**：今日 / 本周学习时长、连续学习、任务完成率、待复盘错题、今日任务与最近资源。
- **学习画像**：表单编辑 + 5 题对话式访谈，AI 提取目标、薄弱点与学习偏好，作为计划与资源生成的上下文。
- **学习计划**：AI 生成可编辑草案 → 保存为模块 / 任务；任务状态流转、计划进度自动重算、由任务直接生成资源。
- **课程方向**：内置 6 门计算机课程（数据结构与算法、Java 程序设计、计算机网络、操作系统、数据库原理、计算机组成原理）及知识点。
- **6 类学习资源**：图文讲义、分层练习、思维导图（Mermaid）、教学动画（沙箱 HTML）、播客稿（浏览器朗读）、记忆闪卡；生成任务异步执行，经过“生成 → 质量审查 → 必要时返修 → 更新图谱”。资源库采用“最新资源突出展示 + 其余资源横向台账列表”，不再是一排同款卡片。
- **视频导览**：资源库内切换到“视频导览”，按课程和知识点实时检索 B 站公开视频，主播放器 + 视频清单直接播放，不写入资源库、不消耗 AI 额度；生成弹窗中不再提供视频课程类型。
- **AI 助手**：SSE 流式回答，结合学习画像、当前计划 / 资源与课程知识库片段（RAG），展示引用来源与 Token 用量，支持停止与重试。
- **知识管理**：ECharts 知识图谱、知识树、笔记增删改查、闪卡间隔复习队列。
- **练习与错题**：自动判分、错因解析、错题归档、AI 逐题讲解、掌握状态切换。
- **学习分析**：学习时长趋势、资源类型分布、知识点掌握度与基于真实记录的观察建议。
- **管理后台**：AI 调用与 Token 统计、用户启停、知识库文档上传（TXT / MD / PDF / DOCX）与检索测试、操作日志。

## 技术要点

| 模块 | 说明 |
| --- | --- |
| 认证 | Spring Security + JWT；过滤器回查用户状态，旧 Token 直接失效返回 401；放行 ASYNC 转发保证 SSE 正常 |
| AI 接入 | 统一 `AiClient` 接口，`DeepSeekAiClient`（真实）与 `MockAiClient`（演示）通过配置切换 |
| 资源生成 | `@Async` 线程池执行，生成 → 审查员评审 → 返修 → 落库 → 更新知识图谱，前端轮询任务进度 |
| 对话 | `SseEmitter` 流式输出，stage / delta / sources / usage 多事件，按场景记录 Token |
| 视频导览 | 先取 B 站匿名指纹 Cookie 再检索，结果内存缓存 10 分钟，规避 412 风控 |
| 知识库 | 上传文档解析为片段，对话前检索片段拼入提示词（RAG） |

## 主要配置项

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `DEEPSEEK_API_KEY` | 空 | DeepSeek API Key |
| `DEEPSEEK_MODEL` | `deepseek-chat` | 模型名 |
| `DEEPSEEK_BASE_URL` | `https://api.deepseek.com` | API 地址 |
| `AI_MOCK_ENABLED` | `false` | `true` 时使用本地 Mock AI 演示 |
| `DB_HOST` / `DB_PORT` / `DB_NAME` / `DB_USERNAME` / `DB_PASSWORD` | localhost / 3306 / zhilan_learning / root / 空 | MySQL 连接 |
| `JWT_SECRET` | 内置开发密钥 | 生产环境请替换为不少于 32 字节的随机串 |
| `CORS_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | 允许的前端来源 |
| `UPLOAD_DIR` | `./uploads` | 知识库上传文件目录 |

## 常见问题

- **启动后端提示 8080 端口被占用**：之前启动的后端进程仍在运行，先结束该进程（`netstat -ano | findstr 8080` 找到 PID 后结束）再启动。
- **生成资源提示 DeepSeek HTTP 401**：API Key 无效或未配置；可检查 Key，或设置 `AI_MOCK_ENABLED=true` 使用演示模式。
- **页面跳回登录页**：登录态已失效（后端重启或数据库重置），重新登录即可。

## 相关文档

- [创建计划](docs/创建计划.md)：需求分析、页面设计与实施计划。
- 代码说明文档：按课程作业要求编写，包含基本信息、系统概述、技术架构、功能截图、核心代码与运行指南。
