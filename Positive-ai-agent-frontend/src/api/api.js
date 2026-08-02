import axios from 'axios';
import { EventSourcePolyfill } from 'event-source-polyfill';
import { getCurrentUser } from './user';
import {
  isUnauthorizedHttpStatus,
  promptLoginRequired
} from '../utils/authGuard';

// 开发走 Vite 代理，生产走 Nginx 同源反代，均使用相对路径
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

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

/**
 * @param {string} url
 * @param {(data: string) => void} onMessage
 * @param {(error: any) => void} [onError]
 * @param {{ heartbeatTimeout?: number }} [options]
 */
async function createSseConnection(url, onMessage, onError, options = {}) {
  // 后端重启后 localStorage 仍有用户信息，必须先校验 Session
  const ok = await assertSession();
  if (!ok) {
    if (onError) {
      onError(new Error('未登录'));
    }
    return null;
  }

  // 默认 45s 无数据会掐断；Manus 搜索+结构化可能超过 1 分钟，拉长到 15 分钟
  const heartbeatTimeout = options.heartbeatTimeout ?? 900_000;

  const eventSource = new EventSourcePolyfill(url, {
    withCredentials: true,
    heartbeatTimeout
  });

  let receivedPayload = false;

  eventSource.onmessage = (event) => {
    if (!event?.data) {
      return;
    }
    // 心跳 / 进度：刷新连接计时，不计入业务断线判断
    if (event.data === '__HEARTBEAT__' || String(event.data).startsWith('__PROGRESS__')) {
      if (onMessage) {
        onMessage(event.data);
      }
      return;
    }
    receivedPayload = true;
    if (onMessage) {
      onMessage(event.data);
    }
  };

  eventSource.onerror = (error) => {
    const status = resolveSseStatus(error, eventSource);
    if (isUnauthorizedHttpStatus(status)) {
      promptLoginRequired();
    } else if (status === 200) {
      assertSession();
    }

    // 正常结束时 EventSource 也会触发 onerror；有业务数据则不当失败
    const closed = eventSource.readyState === EventSourcePolyfill.CLOSED
      || eventSource.readyState === 2;
    if (closed && receivedPayload) {
      eventSource.close();
      if (onError) {
        onError({ type: 'complete', normal: true });
      }
      return;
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

// AI超级智能体应用的SSE连接（长任务：等到完整结果）
export const connectToManusChat = (message, onMessage, onError, chatId) => {
  let url = `${API_BASE_URL}/manus/chat?message=${encodeURIComponent(message)}`;
  if (chatId) {
    url += `&chatId=${encodeURIComponent(chatId)}`;
  }
  return createSseConnection(url, onMessage, onError, { heartbeatTimeout: 900_000 });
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
