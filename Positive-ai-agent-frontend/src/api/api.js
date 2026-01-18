import axios from 'axios';
import { EventSourcePolyfill } from 'event-source-polyfill';

const API_BASE_URL = 'http://localhost:8080/api';

// 创建axios实例
export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
  withCredentials: true
});

// AI陪伴助手应用的SSE连接
export const connectToAccompanyAppSse = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/accompany/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  
  // 使用 EventSourcePolyfill 以支持 withCredentials
  const eventSource = new EventSourcePolyfill(url, {
    withCredentials: true
  });
  
  eventSource.onmessage = (event) => {
    if (onMessage && event.data) {
      onMessage(event.data);
    }
  };
  
  eventSource.onerror = (error) => {
    if (onError) {
      onError(error);
    }
    eventSource.close();
  };
  
  return eventSource;
};

// AI超级智能体应用的SSE连接
export const connectToManusChat = (message, onMessage, onError) => {
  const url = `${API_BASE_URL}/manus/chat?message=${encodeURIComponent(message)}`;
  
  // 使用 EventSourcePolyfill 以支持 withCredentials
  const eventSource = new EventSourcePolyfill(url, {
    withCredentials: true
  });
  
  eventSource.onmessage = (event) => {
    if (onMessage && event.data) {
      onMessage(event.data);
    }
  };
  
  eventSource.onerror = (error) => {
    if (onError) {
      onError(error);
    }
    eventSource.close();
  };
  
  return eventSource;
};

// AI健康助手应用的SSE连接
export const connectToHealthChat = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/health/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  
  // 使用 EventSourcePolyfill 以支持 withCredentials
  const eventSource = new EventSourcePolyfill(url, {
    withCredentials: true
  });
  
  eventSource.onmessage = (event) => {
    if (onMessage && event.data) {
      onMessage(event.data);
    }
  };
  
  eventSource.onerror = (error) => {
    if (onError) {
      onError(error);
    }
    eventSource.close();
  };
  
  return eventSource;
};

// AI法律顾问应用的SSE连接
export const connectToLawChat = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/law/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  
  // 使用 EventSourcePolyfill 以支持 withCredentials
  const eventSource = new EventSourcePolyfill(url, {
    withCredentials: true
  });
  
  eventSource.onmessage = (event) => {
    if (onMessage && event.data) {
      onMessage(event.data);
    }
  };
  
  eventSource.onerror = (error) => {
    if (onError) {
      onError(error);
    }
    eventSource.close();
  };
  
  return eventSource;
};

// AI编程助手应用的SSE连接
export const connectToProgrammingChat = (message, chatId, onMessage, onError) => {
  const url = `${API_BASE_URL}/programming/chat/sse?message=${encodeURIComponent(message)}&chatId=${encodeURIComponent(chatId)}`;
  
  // 使用 EventSourcePolyfill 以支持 withCredentials
  const eventSource = new EventSourcePolyfill(url, {
    withCredentials: true
  });
  
  eventSource.onmessage = (event) => {
    if (onMessage && event.data) {
      onMessage(event.data);
    }
  };
  
  eventSource.onerror = (error) => {
    if (onError) {
      onError(error);
    }
    eventSource.close();
  };
  
  return eventSource;
}; 