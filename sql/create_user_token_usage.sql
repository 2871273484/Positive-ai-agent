-- 用户 Token 用量统计表（关联 user、chatmemory）
CREATE TABLE IF NOT EXISTS user_token_usage
(
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id          BIGINT                                 NOT NULL COMMENT '关联 user.id',
    user_name        VARCHAR(256)                           NOT NULL COMMENT '用户名(必填)',
    conversation_id  VARCHAR(255)                           NULL COMMENT '关联 chatmemory.conversation_id',
    input_tokens     BIGINT       DEFAULT 0                 NOT NULL COMMENT '累计输入 tokens',
    output_tokens    BIGINT       DEFAULT 0                 NOT NULL COMMENT '累计输出 tokens',
    total_tokens     BIGINT       DEFAULT 0                 NOT NULL COMMENT '累计总 tokens',
    call_count       INT          DEFAULT 0                 NOT NULL COMMENT '调用次数',
    create_time      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP NULL,
    update_time      TIMESTAMP    DEFAULT CURRENT_TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP,
    is_delete        TINYINT(1)   DEFAULT 0                 NULL,
    UNIQUE KEY uk_user_id (user_id),
    KEY idx_user_name (user_name),
    KEY idx_conversation_id (conversation_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = '用户对话 Token 累计用量';
