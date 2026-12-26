<p align="center">
  <img src="docs/images/logo.png" alt="Positive AI Agent" width="96" />
</p>

# Positive AI Agent

Positive AI Agent 是前后端一体的多应用 AI 智能体平台。提供陪伴、健康、法律、编程等对话助手，以及可调用搜索、图片、PDF 等工具的 ReAct 超级智能体。后端基于 Spring Boot 3 与 Spring AI，前端基于 Vue 3，并包含用户体系、对话记忆和 Token 统计。

> **正式分支：`UAT`**  
> 日常开发与发布以 `UAT` 为准；请基于 `UAT` 拉取、提交与合并。

<p align="center">
  <img src="docs/images/welcome.jpg" alt="欢迎页" width="900" />
</p>

---

## 界面预览

### 应用入口

![应用入口](docs/images/home.jpg)

### 登录

![登录页](docs/images/login.jpg)

### 超级智能体

![Positive 超级智能体](docs/images/manus.png)

### 领域对话助手

| AI 陪伴助手 | AI 健康助手 |
|:---:|:---:|
| ![AI 陪伴助手](docs/images/accompany.png) | ![AI 健康助手](docs/images/health.png) |

| AI 法律顾问 | AI 编程助手 |
|:---:|:---:|
| ![AI 法律顾问](docs/images/law.png) | ![AI 编程助手](docs/images/programming.png) |

### API 文档

![Knife4j API 文档](docs/images/api-docs.png)

---

## 功能总览

| 模块 | 说明 |
|------|------|
| **Positive 超级智能体** | ReAct 多步规划，自动调用搜索 / 图片 / PDF / 计算等工具 |
| **AI 陪伴助手** | 情感陪伴、日常聊天（SSE 流式） |
| **AI 健康助手** | 健康相关问答（独立前端页） |
| **AI 法律顾问** | 法律相关咨询（独立前端页） |
| **AI 编程助手** | 编程问题解答（独立前端页） |
| **网页搜索** | Firecrawl `firecrawl_search`，结果整理为结构化 Markdown |
| **图片搜索** | Pexels API，聊天内展示图片 |
| **PDF / HTML 生成** | 生成文档并提供在线查看 / 下载 |
| **用户与权限** | 注册登录、Session、普通用户 / 管理员 |
| **用户管理后台** | 管理员增删改查用户、查看 Token 用量详情 |
| **Token 用量统计** | 按用户累计输入 / 输出 / 总 Tokens 与调用次数 |
| **内容安全** | 违禁词顾问拦截 |
| **对话记忆** | 会话短期记忆 + 按用户持久化到 `chatmemory` 表 |
| **RAG 能力** | 文档加载、查询改写、向量库（架构已具备，默认未全开） |
| **文件服务** | PDF / HTML / 通用文件列表与下载 |
| **API 文档** | Knife4j / Swagger |

---

## 技术栈

### 后端

- Java **21**、Spring Boot **3.4.5**
- Spring AI **1.1.x**（当前主模型：**DeepSeek** `deepseek-v4-pro`）
- MySQL + MyBatis-Plus（用户、聊天记忆、Token 用量）
- 可选：PostgreSQL + PGVector（向量检索）
- Hutool、jsoup、iText（PDF）等

### 前端

- Vue **3** + Vite **4**
- Vue Router、Pinia
- Ant Design Vue / Arco Design / Element Plus
- Axios + SSE（`event-source-polyfill`）+ Marked

### 外部服务

| 服务 | 用途 |
|------|------|
| DeepSeek API | 对话与智能体推理 |
| Firecrawl API | 网页搜索（Manus 主搜索） |
| Pexels API | 图片搜索 |

---

## 项目结构

```text
Positive-ai-agent/
├── src/main/java/com/xr/positiveaiagent/
│   ├── agent/              # ReAct 超级智能体（PositiveManus）
│   ├── app/                # 领域应用（陪伴 / 健康 / 法律 / 编程）
│   ├── advisor/            # 日志、违禁词等顾问
│   ├── controller/         # REST / SSE 接口
│   ├── tools/              # 工具：搜索、PDF、图片、计算等
│   ├── chatmemory/         # 多种记忆实现
│   ├── rag/                # RAG 相关组件
│   ├── service/            # 用户、通义风格接口封装等
│   └── config/             # 数据源、模型、CORS 等
├── src/main/resources/
│   ├── application.yml
│   ├── application-local.yml   # 本地密钥（已 gitignore，勿提交）
│   ├── mcp-servers.json
│   └── prohibited-words.txt
├── Positive-ai-agent-frontend/ # Vue 前端
├── Positive-image-search-mcp-server/  # 可选 MCP 图片搜索服务
├── sql/
│   ├── Positive-ai-agent.sql              # 全量建库脚本
│   ├── alter_chatmemory_add_user_id.sql   # chatmemory 增加 user_id
│   └── create_user_token_usage.sql        # 用户 Token 用量表
├── docs/images/            # README 界面截图
├── tmp/                    # 运行时 PDF/HTML/下载文件目录
└── pom.xml
```

---

## 功能详情

### 1. Positive 超级智能体（Manus）

- 入口：前端 `/positive-manus`，后端 `GET /api/manus/chat?message=`
- 基于 **思考 → 行动** 循环，单步通常只调用一个工具
- 搜索完成后自动生成**结构化清单**（学习路线风格 Markdown），页面左上角展示：

  `第 N 步：调用 firecrawl-mcp / generatePDF / doTerminate …`

- 典型能力：联网搜索 → 整理知识 → 搜图 → 生成 PDF → 结束任务

### 2. 领域对话助手

| 前端路由 | 名称 | 接口前缀 |
|----------|------|----------|
| `/accompany` | AI 陪伴助手 | `/api/accompany` |
| `/health` | AI 健康助手 | `/api/health` |
| `/law` | AI 法律顾问 | `/api/law` |
| `/programming` | AI 编程助手 | `/api/programming` |

共性能力：

- 同步对话 / **SSE 流式**对话
- 按 `chatId` 会话记忆
- 登录用户对话写入 `chatmemory`（关联 `user_id`）；前端「清空」只清本地 UI，不删库
- 每次 LLM 调用累计写入 `user_token_usage`
- 日志顾问、违禁词过滤
- 登录态校验（编程助手接口可不强制登录，前端仍可走登录引导）

### 3. 智能体工具箱

| 工具 | 说明 |
|------|------|
| `firecrawl_search` | Firecrawl 网页搜索（主搜索） |
| `searchImage` | Pexels 图片搜索 |
| `generatePDF` | 生成 PDF |
| `generateHtml` / `generateHtmlWithEmbeddedPages` | 生成 HTML 页面 |
| `scrapeWebPage` | 网页抓取 |
| `downloadResource` | 按 URL 下载资源 |
| `readFile` / `writeFile` | 本地临时目录读写 |
| `executeTerminalCommand` | 终端命令 |
| `calculate` / `quickCalc` | 数学计算 |
| `calculateDateDifference` / `calculateFutureDate` | 日期计算 |
| `doTerminate` | 结束本轮任务 |

另有 `BingSearchTool`、`WebSearchTool`、`DatabaseOperationTool` 等实现，当前 Manus **默认注册**以 `ToolRegistration` 为准（搜索走 Firecrawl）。

### 4. 用户系统

- 注册 / 登录 / 登出 / 获取当前用户
- Session Cookie（本地配置约 24 小时）
- 角色：`user`、`admin`
- 管理员：用户分页、新增、更新、删除（`/user-manage`）
- 管理员 **Token 详情**：按用户名搜索，查看输入 / 输出 / 总 Tokens、调用次数、创建与更新时间（`GET /api/token-usage/list/page`）
- 前端未登录使用核心能力时会提示跳转登录

### 5. 聊天持久化与 Token 统计

**聊天记录（`chatmemory`）**

- 字段含 `conversation_id`、`message_type`、`messages`、`user_id` 等
- 接口：`POST /api/chat-memory/append`、`POST /api/chat-memory/update-last`
- 各应用页在发送 / 流式完成后按当前登录用户落库

**Token 用量（`user_token_usage`）**

- 每用户一行（`uk_user_id`），累加 `input_tokens` / `output_tokens` / `total_tokens` / `call_count`
- 领域助手与 Manus（含工具思考与结构化搜索）调用时自动更新
- SQL：`sql/create_user_token_usage.sql`（已并入全量脚本）

已有库升级可执行：

```bash
mysql -u root -p positive_ai_agent < sql/alter_chatmemory_add_user_id.sql
mysql -u root -p positive_ai_agent < sql/create_user_token_usage.sql
```

### 6. 文件与产物

- PDF：`/api/files/pdf/list`、`/api/files/pdf/{filename}`
- HTML：`/api/files/html/list`、`/api/files/html/{filename}`
- 通用文件：`/api/files/file/...`
- 磁盘目录：项目下 `tmp/`（pdf、html、download 等）

### 7. 对话记忆与 RAG

**记忆**

- 运行时：应用内窗口记忆（约 20 条）
- 持久化：登录用户消息写入 MySQL `chatmemory`（见上文 §5）
- 另有文件 Kryo / MyBatis-Plus 等可选实现

**RAG（架构已具备）**

- 文档加载、切分、关键词增强、查询改写
- 内存向量库 / PGVector / 云端顾问等配置类
- 默认运行配置中多数 RAG Bean **未全部启用**，可按需打开

### 8. 其他接口

- **Qwen 风格 API**：`/api/qwen`（文本 / 流式 / 图 / 音视频等路径；当前实现可对接 DeepSeek 配置）
- **API 文档**：`http://localhost:8080/api/swagger-ui.html`（Knife4j 中文）

### 9. MCP（可选）

`mcp-servers.json` 中预置：

- 高德地图 MCP
- Firecrawl MCP
- 本地图片搜索 MCP（`Positive-image-search-mcp-server`）

应用启动默认**排除** MCP Client 自动配置；Manus 搜索通过 HTTP 调用 Firecrawl API，不依赖 MCP 进程即可工作。

---

## 环境要求

- JDK **21**
- Maven **3.x**
- Node.js **18+**（建议）
- MySQL **8.x**
- DeepSeek / Firecrawl / Pexels API Key（完整体验 Manus 建议三者都有）

可选：PostgreSQL（向量）、环境检查脚本 `check-environment.bat` / `check-environment.sh`

---

## 快速开始

### 1. 拉取正式分支

```bash
git clone <你的仓库地址>
cd Positive-ai-agent
git checkout UAT
```

### 2. 数据库

```bash
# 新库：全量脚本（含 chatmemory.user_id、user_token_usage）
mysql -u root -p < sql/Positive-ai-agent.sql

# 已有库：按需执行增量脚本
# mysql -u root -p positive_ai_agent < sql/alter_chatmemory_add_user_id.sql
# mysql -u root -p positive_ai_agent < sql/create_user_token_usage.sql
```

### 3. 本地配置（勿提交密钥）

```bash
# 可参考测试示例
cp src/test/resources/application-test.yml.example src/main/resources/application-local.yml
```

在 `application-local.yml` 中配置至少：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/positive_ai_agent?...
    username: root
    password: your_password
  ai:
    model:
      chat: deepseek
    deepseek:
      api-key: ${DEEPSEEK_API_KEY}
      chat:
        options:
          model: deepseek-v4-pro

firecrawl:
  api-key: ${FIRECRAWL_API_KEY}

pexels:
  api-key: ${PEXELS_API_KEY}
```

> `application-local.yml`、`application-test.yml` 已在 `.gitignore` 中，**不要把真实密钥提交进仓库**。

### 4. 启动后端

```bash
mvn clean package -DskipTests
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

- 服务地址：`http://localhost:8080/api`
- 文档：`http://localhost:8080/api/swagger-ui.html`

### 5. 启动前端

```bash
cd Positive-ai-agent-frontend
npm install
npm run dev
```

- 访问：`http://localhost:3000`
- 开发代理：`/api` → `http://localhost:8080`

生产构建：

```bash
npm run build
npm run preview
```

---

## 前端页面

| 路径 | 页面 | 预览 |
|------|------|------|
| `/` | 欢迎页 | [welcome.jpg](docs/images/welcome.jpg) |
| `/login` | 登录 | [login.jpg](docs/images/login.jpg) |
| `/home` | 应用入口 | [home.jpg](docs/images/home.jpg) |
| `/positive-manus` | 超级智能体 | [manus.png](docs/images/manus.png) |
| `/accompany` | 陪伴助手 | [accompany.png](docs/images/accompany.png) |
| `/health` | 健康助手 | [health.png](docs/images/health.png) |
| `/law` | 法律顾问 | [law.png](docs/images/law.png) |
| `/programming` | 编程助手 | [programming.png](docs/images/programming.png) |
| `/user-manage` | 用户管理 / Token 详情（管理员） | — |

---

## 分支说明

| 分支 | 用途 |
|------|------|
| **`UAT`** | **正式分支**（当前发布与协作基准） |
| `master` | 历史主干，不以它为准 |
| 其他 feature 分支 | 功能开发，合并回 `UAT` |

推荐工作流：

```bash
git checkout UAT
git pull origin UAT
git checkout -b feat/your-feature
# ... 开发并提交 ...
# 合并 / 提 PR 到 UAT
```

---

## 常见问题

1. **搜索无结果 / 报错**  
   检查 `firecrawl.api-key` 是否配置，网络是否可访问 `api.firecrawl.dev`。

2. **图片搜不到**  
   检查 `pexels.api-key`。

3. **登录后仍提示未登录**  
   确认前后端同域 Cookie / `withCredentials`，后端 Session 是否仍有效；重启后端后需重新登录。

4. **PDF 打不开**  
   确认 `tmp/pdf` 已生成，并通过 `/api/files/pdf/...` 访问。

5. **端口占用**  
   后端默认 `8080`，前端 Vite 默认 `3000`，可在配置中修改。

---

## 安全提示

- 勿将 `application-local.yml`、真实 API Key、数据库密码提交到 Git
- 生产环境请更换默认管理员密码策略、限制终端工具与文件工具权限
- `executeTerminalCommand`、文件读写具有较高风险，公网部署务必收紧

---

## License

内部 / 学习项目，按团队约定使用。
