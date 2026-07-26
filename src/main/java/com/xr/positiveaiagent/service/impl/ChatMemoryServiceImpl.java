package com.xr.positiveaiagent.service.impl;

import cn.hutool.json.JSONConfig;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xr.positiveaiagent.domain.ChatMemory;
import com.xr.positiveaiagent.mapper.ChatMemoryMapper;
import com.xr.positiveaiagent.model.dto.chat.ChatMemoryAppendRequest;
import com.xr.positiveaiagent.service.ChatMemoryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 聊天记忆服务实现类
 */
@Slf4j
@Service
public class ChatMemoryServiceImpl extends ServiceImpl<ChatMemoryMapper,ChatMemory>
        implements ChatMemoryService {

    private final JSONConfig jsonConfig;

    public ChatMemoryServiceImpl() {
        this.jsonConfig = new JSONConfig().setIgnoreNullValue(true);
        log.info("初始化Mybatis-Plus聊天记忆服务");
    }

    @Override
    @Transactional
    public void addMessages(String conversationId, List<Message> messages) {
        if (messages == null || messages.isEmpty() || conversationId == null) {
            return;
        }

        // 获取当前最大序号
        Integer maxOrder = baseMapper.getMaxOrder(conversationId);
        int nextOrder = (maxOrder != null ? maxOrder : 0) + 1;

        // 将SpringAI消息转换为实体
        List<ChatMemory> entities = new ArrayList<>();
        for (int i = 0; i < messages.size(); i++) {
            Message message = messages.get(i);
            int order = nextOrder + i;

            ChatMemory entity = ChatMemory.builder()
                    .conversationId(conversationId)
                    .messageOrder(order)
                    .messageType(message.getMessageType().toString())
                    .content(message.getText())
                    .messageJson(serializeMessage(message))
                    .createTime(new Date())
                    .updateTime(new Date())
                    .isDelete(false)
                    .build();

            entities.add(entity);
        }

        // 批量保存
        saveBatch(entities);
        log.info("已添加 {} 条消息到会话 {}", messages.size(), conversationId);
    }

    @Override
    @Transactional
    public int appendUserConversationMessages(Long userId, ChatMemoryAppendRequest request) {
        if (userId == null || request == null
                || request.getConversationId() == null || request.getConversationId().isBlank()
                || request.getMessages() == null || request.getMessages().isEmpty()) {
            return 0;
        }

        String conversationId = request.getConversationId().trim();
        Integer maxOrder = baseMapper.getMaxOrderByUser(userId, conversationId);
        int nextOrder = (maxOrder != null ? maxOrder : 0) + 1;

        List<ChatMemory> entities = new ArrayList<>();
        Date now = new Date();
        for (int i = 0; i < request.getMessages().size(); i++) {
            ChatMemoryAppendRequest.MessageItem item = request.getMessages().get(i);
            if (item == null || item.getContent() == null) {
                continue;
            }
            String type = normalizeMessageType(item.getMessageType());
            String content = item.getContent();
            String messageJson = item.getMessageJson();
            if (messageJson == null || messageJson.isBlank()) {
                Map<String, Object> map = new HashMap<>();
                map.put("type", type);
                map.put("text", content);
                map.put("appType", request.getAppType());
                map.put("userId", userId);
                messageJson = JSONUtil.toJsonStr(map, jsonConfig);
            }

            entities.add(ChatMemory.builder()
                    .userId(userId)
                    .conversationId(conversationId)
                    .messageOrder(nextOrder + entities.size())
                    .messageType(type)
                    .content(content)
                    .messageJson(messageJson)
                    .createTime(now)
                    .updateTime(now)
                    .isDelete(false)
                    .build());
        }

        if (entities.isEmpty()) {
            return 0;
        }
        saveBatch(entities);
        log.info("用户 {} 会话 {} 追加写入 {} 条消息", userId, conversationId, entities.size());
        return entities.size();
    }

    @Override
    @Transactional
    public boolean updateLastMessage(Long userId, String conversationId, ChatMemoryAppendRequest.MessageItem item) {
        if (userId == null || conversationId == null || conversationId.isBlank() || item == null) {
            return false;
        }
        LambdaQueryWrapper<ChatMemory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ChatMemory::getUserId, userId)
                .eq(ChatMemory::getConversationId, conversationId.trim())
                .eq(ChatMemory::getIsDelete, false)
                .orderByDesc(ChatMemory::getMessageOrder)
                .last("LIMIT 1");
        ChatMemory last = getOne(wrapper, false);
        if (last == null) {
            return false;
        }
        String type = normalizeMessageType(item.getMessageType());
        String content = item.getContent() == null ? "" : item.getContent();
        String messageJson = item.getMessageJson();
        if (messageJson == null || messageJson.isBlank()) {
            Map<String, Object> map = new HashMap<>();
            map.put("type", type);
            map.put("text", content);
            map.put("userId", userId);
            messageJson = JSONUtil.toJsonStr(map, jsonConfig);
        }
        last.setMessageType(type);
        last.setContent(content);
        last.setMessageJson(messageJson);
        last.setUpdateTime(new Date());
        return updateById(last);
    }

    private String normalizeMessageType(String messageType) {
        if (messageType == null || messageType.isBlank()) {
            return "USER";
        }
        String t = messageType.trim().toUpperCase(Locale.ROOT);
        if ("ASSISTANT".equals(t) || "AI".equals(t) || "BOT".equals(t)) {
            return "ASSISTANT";
        }
        if ("SYSTEM".equals(t)) {
            return "SYSTEM";
        }
        if ("USER".equals(t) || "HUMAN".equals(t)) {
            return "USER";
        }
        // 前端 isUser: true/false 映射兜底
        if ("FALSE".equals(t) || "0".equals(t)) {
            return "ASSISTANT";
        }
        return "USER";
    }

    @Override
    public List<Message> getMessages(String conversationId, int lastN) {
        List<ChatMemory> entities;

        if (lastN > 0) {
            // 获取最近的N条消息
            entities = baseMapper.getLatestMessages(conversationId, lastN);
        } else {
            // 获取全部消息
            LambdaQueryWrapper<ChatMemory> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ChatMemory::getConversationId, conversationId)
                    .eq(ChatMemory::getIsDelete, false)
                    .orderByDesc(ChatMemory::getMessageOrder);
            entities = list(wrapper);
        }

        // 将实体转换为SpringAI消息
        List<Message> messages = convertToMessages(entities);
        log.info("已从会话 {} 中检索到 {} 条消息", conversationId, messages.size());
        return messages;
    }

    @Override
    @Transactional
    public void clearMessages(String conversationId) {
        // 逻辑删除所有会话消息
        int count = baseMapper.logicalDeleteByConversationId(conversationId);
        log.info("已从会话 {} 中逻辑删除 {} 条消息", conversationId, count);
    }

    /**
     * 将消息序列化为JSON字符串
     */
    private String serializeMessage(Message message) {
        Map<String, Object> map = new HashMap<>();
        map.put("type", message.getMessageType().toString());
        map.put("text", message.getText());

        // 添加消息类名，便于反序列化
        if (message instanceof UserMessage) {
            map.put("messageClass", "UserMessage");
        } else if (message instanceof AssistantMessage) {
            map.put("messageClass", "AssistantMessage");
        } else if (message instanceof SystemMessage) {
            map.put("messageClass", "SystemMessage");
        } else {
            map.put("messageClass", "OtherMessage");
        }

        return JSONUtil.toJsonStr(map, jsonConfig);
    }

    /**
     * 将实体列表转换为SpringAI消息列表
     */
    private List<Message> convertToMessages(List<ChatMemory> entities) {
        return entities.stream()
                .map(this::convertToMessage)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * 将单个实体转换为SpringAI消息
     */
    private Message convertToMessage(ChatMemory entity) {
        String messageType = entity.getMessageType();
        String content = entity.getContent();

        // 基于消息类型创建相应的消息实例
        switch (messageType) {
            case "USER":
                return new UserMessage(content);
            case "ASSISTANT":
                return new AssistantMessage(content);
            case "SYSTEM":
                return new SystemMessage(content);
            default:
                log.warn("未知的消息类型: {}", messageType);
                return new AssistantMessage("未知消息类型: " + content);
        }
    }
}
