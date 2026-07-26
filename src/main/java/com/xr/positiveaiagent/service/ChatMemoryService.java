package com.xr.positiveaiagent.service;


import com.baomidou.mybatisplus.extension.service.IService;
import com.xr.positiveaiagent.domain.ChatMemory;
import com.xr.positiveaiagent.model.dto.chat.ChatMemoryAppendRequest;
import org.springframework.ai.chat.messages.Message;

import java.util.List;

/**
 * 聊天记忆服务接口
 */
public interface ChatMemoryService extends IService<ChatMemory> {

    /**
     * 添加多条消息
     *
     * @param conversationId 会话ID
     * @param messages       消息列表
     */
    void addMessages(String conversationId, List<Message> messages);

    /**
     * 按登录用户追加前端对话消息（写入 chatmemory，关联 user.id）
     * 清空页面不会调用删除，历史永久保留
     */
    int appendUserConversationMessages(Long userId, ChatMemoryAppendRequest request);

    /**
     * 更新指定会话最后一条消息内容（用于 SSE 流式过程中内容变化）
     */
    boolean updateLastMessage(Long userId, String conversationId, ChatMemoryAppendRequest.MessageItem item);

    /**
     * 获取会话消息
     *
     * @param conversationId 会话ID
     * @param lastN          获取的消息数量，正数表示获取前N条，0或负数表示获取全部
     * @return 消息列表
     */
    List<Message> getMessages(String conversationId, int lastN);

    /**
     * 清除会话消息（逻辑删除）
     * 注意：前端「清空对话」不会调用此方法，仅清页面展示
     *
     * @param conversationId 会话ID
     */
    void clearMessages(String conversationId);

}
