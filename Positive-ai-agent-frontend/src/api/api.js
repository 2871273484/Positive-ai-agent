import axios from 'axios';
import { EventSourcePolyfill } from 'event-source-polyfill';
import { getCurrentUser } from './user';
import {
  isUnauthorizedHttpStatus,
  promptLoginRequired
} from '../utils/authGuard';

const API_BASE_URL = 'http://localhost:8080/api';

// 创建axios实例
export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true
});

/**
 * 向后端校验 Session 是否仍有效。
 * 失效时 user.js 拦截器会弹出「去登录」提示。
 */
export async function assertSession() {
  try {
    await getCurrentUser();
    return true;
  } catch {
    return false;
  }
}

function resolveSseStatus(error, eventSource) {
  return error?.status || eventSource?.status || 0;
}

async function createSseConnection(url, onMessage, onError) {
  // 后端重启后 localStorage 仍有用户信息，必须先校验 Session
  const ok = await assertSession();
  if (!ok) {
    if (onError) {
      onError(new Error('未登录'));
    }
    return null;
  }

  const eventSource = new EventSourcePolyfill(url, {
    withCredentials: true
  });

  eventSource.onmessage = (event) => {
    if (onMessage && event.data) {
      onMessage(event.data);
    }
  };

  eventSource.onerror = (error) => {
    const status = resolveSseStatus(error, eventSource);
    if (isUnauthorizedHttpStatus(status)) {
      promptLoginRequired();
    } else if (status === 200) {
      // 部分场景返回 HTTP 200 + JSON（非 text/event-stream），再确认一次登录态
      assertSession();
    }
    if (onError) {
      onError(error);
    }
    eventSource.close();
  };

  return eventSource;
}

// AI陪伴助手应用的SSE连接
export const connectToAccompanyAppSse = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/accompany/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  return createSseConnection(url, onMessage, onError);
};

// AI超级智能体应用的SSE连接
export const connectToManusChat = (message, onMessage, onError) => {
  const url = `${API_BASE_URL}/manus/chat?message=${encodeURIComponent(message)}`;
  return createSseConnection(url, onMessage, onError);
};

// AI健康助手应用的SSE连接
export const connectToHealthChat = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/health/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  return createSseConnection(url, onMessage, onError);
};

// AI法律顾问应用的SSE连接
export const connectToLawChat = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/law/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  return createSseConnection(url, onMessage, onError);
};

// AI编程助手应用的SSE连接
export const connectToProgrammingChat = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/programming/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  return createSseConnection(url, onMessage, onError);
};
