-- 已有库升级：chatmemory 关联 user.id
-- 在 positive_ai_agent 库执行

ALTER TABLE chatmemory
    ADD COLUMN user_id BIGINT NULL COMMENT '关联 user.id' AFTER id;

CREATE INDEX idx_user_id ON chatmemory (user_id);
CREATE INDEX idx_user_conversation ON chatmemory (user_id, conversation_id);
