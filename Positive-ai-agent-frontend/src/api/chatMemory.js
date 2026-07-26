import { apiClient } from './api';

/**
 * 追加写入服务端 chatmemory（关联登录用户 id）
 * 失败不影响页面本地对话
 */
export function appendChatMemory(payload) {
  return apiClient.post('/chat-memory/append', payload);
}

/**
 * 更新当前会话最后一条消息（流式过程）
 */
export function updateLastChatMemory(payload) {
  return apiClient.post('/chat-memory/update-last', payload);
}
