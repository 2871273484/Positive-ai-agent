package com.xr.positiveaiagent.chatmemory;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 简单的内存对话记忆实现
 * 兼容新版本的 ChatMemory 接口
 */
@Slf4j
public class SimpleInMemoryChatMemory implements ChatMemory {

    private final Map<String, List<Message>> conversationMemory = new ConcurrentHashMap<>();

    @Override
    public void add(String conversationId, Message message) {
        conversationMemory.computeIfAbsent(conversationId, k -> new ArrayList<>()).add(message);
        log.debug("添加消息到会话 {}: {}", conversationId, message.getMessageType());
    }

    @Override
    public void add(String conversationId, List<Message> messages) {
        conversationMemory.computeIfAbsent(conversationId, k -> new ArrayList<>()).addAll(messages);
        log.debug("添加 {} 条消息到会话 {}", messages.size(), conversationId);
    }

    @Override
    public List<Message> get(String conversationId) {
        List<Message> messages = conversationMemory.getOrDefault(conversationId, new ArrayList<>());
        log.debug("获取会话 {} 的所有消息，共 {} 条", conversationId, messages.size());
        return new ArrayList<>(messages);
    }

    @Override
    public void clear(String conversationId) {
        conversationMemory.remove(conversationId);
        log.debug("清除会话 {} 的所有消息", conversationId);
    }
}
