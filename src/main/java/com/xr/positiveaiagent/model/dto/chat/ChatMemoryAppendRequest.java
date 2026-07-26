package com.xr.positiveaiagent.model.dto.chat;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 前端追加写入 chatmemory 的请求
 */
@Data
public class ChatMemoryAppendRequest implements Serializable {

    /**
     * 前端会话 ID（chatId）
     */
    private String conversationId;

    /**
     * 应用标识：manus / accompany / health / law / programming
     */
    private String appType;

    /**
     * 待追加的消息（通常为尚未同步的增量）
     */
    private List<MessageItem> messages;

    @Data
    public static class MessageItem implements Serializable {
        /**
         * USER / ASSISTANT
         */
        private String messageType;

        /**
         * 展示用文本
         */
        private String content;

        /**
         * 可选：完整消息 JSON（含 isUser、timestamp 等）
         */
        private String messageJson;
    }
}
