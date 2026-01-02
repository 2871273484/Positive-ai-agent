# 开发指南

## 快速测试

### 1. 启动项目
```bash
npm run dev
```

### 2. 测试流程

#### 测试主页
1. 访问 `http://localhost:5173`
2. 查看五个应用卡片是否正常显示
3. 测试卡片悬停效果
4. 测试响应式布局（调整浏览器窗口大小）

#### 测试 AI 情感顾问
1. 点击"情感顾问"卡片
2. 确认页面标题和主题色（粉色）
3. 查看欢迎消息
4. 输入测试消息：
   - "如何表白成功率更高？"
   - "异地恋如何维持感情？"
5. 观察 SSE 流式响应
6. 测试清空会话功能
7. 测试返回主页功能

#### 测试 AI 美食助手
1. 点击"美食专家"卡片
2. 确认主题色（橙色）
3. 输入测试消息：
   - "推荐 3 道简单的家常菜"
   - "红烧肉的详细做法"
4. 观察流式响应

#### 测试 AI 旅行规划师
1. 点击"旅行规划"卡片
2. 确认主题色（青色）
3. 输入测试消息：
   - "北京 3 日游攻略"
   - "三亚亲子游推荐"
4. 观察流式响应

#### 测试 AI 编程助手
1. 点击"编程助手"卡片
2. 确认主题色（紫色）
3. 输入测试消息：
   - "用 Java 实现单例模式"
   - "Vue3 生命周期钩子详解"
4. 测试代码高亮功能
5. 测试复制代码按钮

#### 测试 AI 超级智能体
1. 点击"Positive超级智能体"卡片
2. 确认主题色（蓝色）
3. 输入测试消息：
   - "计算 1+2+...+100 的和"
   - "介绍一下量子计算"
4. 观察流式响应

## 常见问题排查

### 1. SSE 连接失败
**症状**: 消息发送后没有响应，状态显示"连接错误"

**排查步骤**:
1. 检查后端服务是否启动（`http://localhost:8080`）
2. 检查浏览器 Console 是否有 CORS 错误
3. 检查 Network 面板的 EventStream 请求状态
4. 确认后端接口路径是否正确

**解决方案**:
```javascript
// 后端需要配置 CORS
@CrossOrigin(origins = "*")
@RestController
public class AiController {
    // ...
}
```

### 2. 消息不显示
**症状**: 发送消息后，聊天区域没有新消息

**排查步骤**:
1. 打开 Vue DevTools 查看 `messages` 数组
2. 检查 Console 是否有 JavaScript 错误
3. 确认 SSE 消息格式是否正确

**解决方案**:
- 后端返回的消息应该是纯文本字符串
- 消息结束时返回 `[DONE]`

### 3. 代码高亮不工作
**症状**: 编程助手中代码块没有高亮显示

**排查步骤**:
1. 确认消息内容包含 ``` 代码块标记
2. 检查 `enableCodeHighlight` prop 是否传递
3. 查看 Console 是否有错误

**示例代码块格式**:
````
```javascript
function hello() {
  console.log('Hello World');
}
```
````

### 4. 会话 ID 不保存
**症状**: 刷新页面后会话 ID 改变

**排查步骤**:
1. 打开浏览器 DevTools → Application → Local Storage
2. 查看是否有对应的 chatId 键值
3. 检查 localStorage 是否被禁用

**解决方案**:
```javascript
// 确保 localStorage 可用
if (typeof(Storage) !== "undefined") {
  localStorage.setItem('love_chatId', chatId.value)
}
```

### 5. 自动重连不工作
**症状**: 网络中断后无法自动恢复连接

**排查步骤**:
1. 查看 Console 日志中的重连尝试信息
2. 确认 `SSEConnection` 类的 `maxReconnectAttempts` 设置
3. 检查网络状态

**配置重连参数**:
```javascript
// src/api/index.js
this.maxReconnectAttempts = 3  // 最大重连次数
this.reconnectDelay = 2000     // 重连延迟（毫秒）
```

## API 接口测试

### 使用 curl 测试 SSE 接口

```bash
# 测试 AI 情感顾问
curl -N "http://localhost:8080/api/ai/love_app/chat/sse?message=你好&chatId=test123"

# 测试 AI 美食助手
curl -N "http://localhost:8080/api/ai/food_app/chat/sse?message=推荐美食&chatId=test123"

# 测试 AI 旅行规划师
curl -N "http://localhost:8080/api/ai/travel_app/chat/sse?message=旅行攻略&chatId=test123"

# 测试 AI 编程助手
curl -N "http://localhost:8080/api/ai/programmingApp_app/chat/sse?message=编程问题&chatId=test123"

# 测试 AI 超级智能体
curl -N "http://localhost:8080/api/ai/manus/chat?message=你好&chatId=test123"
```

### 使用浏览器测试

在浏览器 Console 中执行：

```javascript
// 创建 SSE 连接
const eventSource = new EventSource('http://localhost:8080/api/ai/love_app/chat/sse?message=你好&chatId=test123')

eventSource.onmessage = (event) => {
  console.log('收到消息:', event.data)
}

eventSource.onerror = (error) => {
  console.error('连接错误:', error)
}

// 关闭连接
// eventSource.close()
```

## 性能优化建议

### 1. 消息渲染优化
- 使用虚拟滚动处理大量消息
- 限制历史消息数量（如最多保留 100 条）

### 2. 网络优化
- 实现消息缓存机制
- 使用防抖处理用户输入

### 3. 代码分割
- 路由懒加载（已实现）
- 组件按需加载

## 扩展开发

### 添加新的 AI 应用

1. **创建页面组件**
```vue
<!-- src/views/NewApp.vue -->
<template>
  <div class="new-app-container">
    <!-- 复制其他应用的结构 -->
  </div>
</template>
```

2. **添加路由**
```javascript
// src/router/index.js
{
  path: '/new-app',
  name: 'NewApp',
  component: () => import('../views/NewApp.vue')
}
```

3. **添加 API 接口**
```javascript
// src/api/index.js
export const chatWithNewApp = (message, chatId) => {
  return connectSSE('/ai/new_app/chat/sse', { message, chatId })
}
```

4. **更新主页**
```vue
<!-- src/views/Home.vue -->
<div class="app-card" @click="navigateTo('/new-app')">
  <div class="app-icon new-icon">🎯</div>
  <div class="app-info">
    <div class="app-title">新应用</div>
    <div class="app-desc">应用描述</div>
  </div>
</div>
```

### 自定义消息格式

在 `ChatRoom.vue` 的 `formatMessage` 方法中添加自定义格式化逻辑：

```javascript
const formatMessage = (content) => {
  let formatted = content
  
  // 添加自定义格式化
  formatted = formatted.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
  formatted = formatted.replace(/\*(.*?)\*/g, '<em>$1</em>')
  
  return formatted
}
```

## 调试技巧

### 1. Vue DevTools
- 安装 Vue DevTools 浏览器扩展
- 查看组件树和状态
- 监听事件触发

### 2. Network 面板
- 筛选 EventStream 类型请求
- 查看 SSE 消息流
- 检查请求参数

### 3. Console 日志
```javascript
// 在关键位置添加日志
console.log('发送消息:', message)
console.log('收到响应:', data)
console.log('当前状态:', connectionStatus.value)
```

### 4. 断点调试
- 在 Chrome DevTools 中设置断点
- 单步执行代码
- 查看变量值

## 部署建议

### 1. 环境变量配置
```bash
# .env.production
VITE_API_BASE_URL=/api
```

### 2. Nginx 配置
```nginx
server {
    listen 80;
    server_name your-domain.com;
    
    location / {
        root /var/www/html;
        try_files $uri $uri/ /index.html;
    }
    
    location /api {
        proxy_pass http://localhost:8080;
        proxy_http_version 1.1;
        proxy_set_header Connection "";
        proxy_buffering off;
        proxy_cache off;
    }
}
```

### 3. Docker 部署
```dockerfile
FROM node:18-alpine as build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

## 联系方式

如有问题，请联系开发团队或提交 Issue。
