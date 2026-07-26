import { appendChatMemory, updateLastChatMemory } from '@/api/chatMemory';

/**
 * 本地展示 + 服务端追加持久化（清空只清页面，不删库）
 */
export function createChatHistoryStore({ chatIdRef, messagesRef, appType }) {
  const persistedCountKey = () => `chat_persisted_count_${appType}_${chatIdRef.value}`;
  let syncTimer = null;

  const loadMessages = () => {
    const savedMessages = localStorage.getItem(`chat_messages_${chatIdRef.value}`);
    if (savedMessages) {
      try {
        messagesRef.value = JSON.parse(savedMessages);
      } catch {
        messagesRef.value = [];
      }
    }
  };

  const getPersistedCount = () => {
    const n = Number(localStorage.getItem(persistedCountKey()) || '0');
    return Number.isFinite(n) && n >= 0 ? n : 0;
  };

  const setPersistedCount = (n) => {
    localStorage.setItem(persistedCountKey(), String(n));
  };

  const toServerMessage = (msg) => {
    const isUser = !!msg.isUser;
    return {
      messageType: isUser ? 'USER' : 'ASSISTANT',
      content: msg.content == null ? '' : String(msg.content),
      messageJson: JSON.stringify({
        appType,
        isUser,
        content: msg.content,
        timestamp: msg.timestamp,
        senderName: msg.senderName
      })
    };
  };

  const syncToServer = () => {
    const userInfo = localStorage.getItem('userInfo');
    if (!userInfo || !chatIdRef.value) {
      return;
    }

    const list = messagesRef.value || [];
    const len = list.length;
    if (len === 0) {
      return;
    }

    let last = getPersistedCount();
    if (last > len) {
      last = 0;
      setPersistedCount(0);
    }

    if (last < len) {
      const pending = list.slice(last);
      const syncIndex = len;
      appendChatMemory({
        conversationId: chatIdRef.value,
        appType,
        messages: pending.map(toServerMessage)
      })
        .then(() => setPersistedCount(syncIndex))
        .catch((err) => {
          console.warn('对话历史写入数据库失败:', err?.message || err);
        });
      return;
    }

    // 条数未增加：流式更新最后一条内容
    const latest = list[len - 1];
    updateLastChatMemory({
      conversationId: chatIdRef.value,
      appType,
      messages: [toServerMessage(latest)]
    }).catch((err) => {
      console.warn('对话历史更新失败:', err?.message || err);
    });
  };

  const saveMessages = () => {
    localStorage.setItem(`chat_messages_${chatIdRef.value}`, JSON.stringify(messagesRef.value));
    if (syncTimer) {
      clearTimeout(syncTimer);
    }
    // 防抖：流式输出时合并写入，避免打爆接口
    syncTimer = setTimeout(syncToServer, 400);
  };

  /**
   * 仅清空页面与本地缓存，数据库记录保留
   */
  const clearMessagesLocalOnly = () => {
    if (syncTimer) {
      clearTimeout(syncTimer);
      syncTimer = null;
    }
    messagesRef.value = [];
    localStorage.removeItem(`chat_messages_${chatIdRef.value}`);
    setPersistedCount(0);
  };

  return {
    loadMessages,
    saveMessages,
    clearMessagesLocalOnly
  };
}
