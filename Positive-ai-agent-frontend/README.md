# PositiveAI 超级智能体应用平台

一个基于 Vue3 + Axios 的前端项目，集成五大 AI 应用，支持 SSE 流式实时对话。

## 🚀 项目概述

本项目包含五个独立的 AI 应用页面：

1. **AI 情感顾问** ❤️ - 情感咨询、恋爱建议
2. **AI 美食助手** 🍜 - 美食推荐、做法指导
3. **AI 旅行规划师** ✈️ - 旅行攻略、景点推荐
4. **AI 编程助手** 💻 - 编程问题解答、代码生成（支持代码高亮）
5. **AI 超级智能体** 🤖 - 多领域通用智能对话

## 📦 技术栈

- **前端框架**: Vue 3 (Composition API)
- **路由管理**: Vue Router 4
- **HTTP 客户端**: Axios
- **构建工具**: Vite
- **SEO 优化**: @vueuse/head
- **样式**: Scoped CSS

## 🏗️ 项目结构

```
src/
├── api/
│   └── index.js                    # API 接口封装（SSE 连接管理）
├── components/
│   ├── AiAvatarFallback.vue       # AI 头像组件
│   ├── AppFooter.vue              # 页脚组件
│   └── ChatRoom.vue               # 聊天室组件（支持代码高亮）
├── views/
│   ├── Home.vue                   # 主页
│   ├── LoveMaster.vue             # AI 情感顾问
│   ├── FoodAssistant.vue          # AI 美食助手
│   ├── TravelPlanner.vue          # AI 旅行规划师
│   ├── ProgrammingAssistant.vue   # AI 编程助手
│   └── SuperAgent.vue             # AI 超级智能体
├── router/
│   └── index.js                   # 路由配置
├── App.vue                        # 根组件
└── main.js                        # 入口文件
```

## 🔌 后端接口配置

### 接口地址
- **开发环境**: `http://localhost:8080/api`
- **生产环境**: `/api`（相对路径）

### 接口列表

| 应用 | 接口路径 | 方法 | 参数 |
|------|---------|------|------|
| AI 情感顾问 | `/ai/love_app/chat/sse` | GET (SSE) | `message`, `chatId` |
| AI 美食助手 | `/ai/food_app/chat/sse` | GET (SSE) | `message`, `chatId` |
| AI 旅行规划师 | `/ai/travel_app/chat/sse` | GET (SSE) | `message`, `chatId` |
| AI 编程助手 | `/ai/programmingApp_app/chat/sse` | GET (SSE) | `message`, `chatId` |
| AI 超级智能体 | `/ai/manus/chat` | GET (SSE) | `message`, `chatId` |

## 🎯 核心功能

### 1. SSE 流式对话
- 实时接收 AI 响应
- 自动重连机制（最多 3 次，间隔 2 秒）
- 连接状态提示（连接中、已连接、连接错误）
- 页面关闭时自动断开连接

### 2. 会话管理
- 自动生成唯一会话 ID（UUID 格式）
- localStorage 持久化存储会话 ID
- 支持清空会话功能
- 刷新页面保留会话历史

### 3. 聊天界面
- 用户消息右对齐（蓝色背景）
- AI 消息左对齐（灰色背景）
- 自动滚动到最新消息
- 消息时间戳显示
- 打字动画效果

### 4. 编程助手特色功能
- 代码块语法高亮
- 一键复制代码
- 支持多种编程语言
- 行内代码样式

### 5. 输入增强
- 多行输入支持
- Enter 键换行
- Ctrl/Cmd + Enter 发送消息
- 输入框自适应高度

## 🚀 快速开始

### 安装依赖
```bash
npm install
```

### 启动开发服务器
```bash
npm run dev
```
项目将在 `http://localhost:5173` 启动

### 构建生产版本
```bash
npm run build
```

### 预览生产版本
```bash
npm run preview
```

## 💡 使用说明

### 1. 主页导航
- 点击任意应用卡片进入对应的聊天页面
- 赛博朋克风格设计，支持响应式布局

### 2. 聊天交互
- 在输入框输入消息
- 点击"发送"按钮或按 Ctrl+Enter 发送
- 点击"清空"按钮清空当前会话
- 点击"返回"按钮回到主页

### 3. 会话 ID 管理
- 每个应用独立维护会话 ID
- 存储在 localStorage 中
- 格式：`{应用名}_{时间戳}_{随机字符串}`
- 清空会话时自动生成新的 ID

### 4. 代码高亮（编程助手）
- 使用 ``` 包裹代码块
- 支持语言标识：```javascript, ```python 等
- 代码块右上角显示"复制代码"按钮
- 行内代码使用 ` 包裹

## 🎨 页面主题

每个应用都有独特的主题色：

- **AI 情感顾问**: 粉色渐变 (#ff6b8b → #ff8e8e)
- **AI 美食助手**: 橙色渐变 (#ff9500 → #ff5e3a)
- **AI 旅行规划师**: 青色渐变 (#00c9ff → #92fe9d)
- **AI 编程助手**: 紫色渐变 (#667eea → #764ba2)
- **AI 超级智能体**: 蓝色渐变 (#3f51b5 → #5677fc)

## 🔧 配置说明

### 修改后端地址
编辑 `src/api/index.js` 文件：

```javascript
const API_BASE_URL = process.env.NODE_ENV === 'production' 
 ? '/api' 
 : 'http://localhost:8080/api' // 修改为你的后端地址
```

### 自定义主题
每个页面的样式都在对应的 `.vue` 文件的 `<style scoped>` 部分，可以自由修改。

## 📱 响应式设计

项目完全支持移动端：
- 平板设备（768px）
- 手机设备（480px）
- 自适应布局和字体大小

## 🌐 浏览器兼容性

- ✅ Chrome/Edge (推荐)
- ✅ Firefox
- ✅ Safari
- ❌ IE (不支持 EventSource API)

## 🔒 注意事项

1. **CORS 配置**: 确保后端配置了正确的 CORS 策略
2. **SSE 超时**: 后端 SseEmitter 建议设置 3 分钟超时
3. **消息格式**: 后端返回 `[DONE]` 表示消息结束
4. **网络状态**: 网络中断时会自动尝试重连

## 📝 开发建议

1. 使用 Chrome DevTools 的 Network 面板查看 SSE 连接
2. EventStream 类型的请求可以看到实时消息流
3. 检查 Console 面板的错误日志
4. 使用 Vue DevTools 调试组件状态

## 🤝 贡献指南

欢迎提交 Issue 和 Pull Request！

## 📄 许可证

MIT License

## 👨‍💻 作者

Positive - PositiveAI 超级智能体应用平台

---

**祝你使用愉快！如有问题，请随时联系。** 🎉
