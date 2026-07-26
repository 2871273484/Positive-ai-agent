-- 创建数据库（如果不存在）
CREATE DATABASE IF NOT EXISTS positive_ai_agent CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 创建对话记忆表
CREATE TABLE IF NOT EXISTS chatmemory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL COMMENT '关联 user.id',
    conversation_id VARCHAR(255) NOT NULL,
    message_order INT NOT NULL,
    message_type VARCHAR(50) NOT NULL,
    content TEXT NOT NULL,
    message_json TEXT NOT NULL,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    is_delete BOOLEAN DEFAULT 0,
    INDEX idx_user_id (user_id),
    INDEX idx_conversation_id (conversation_id),
    INDEX idx_user_conversation (user_id, conversation_id),
    INDEX idx_conversation_order (conversation_id, message_order),
    INDEX idx_is_delete (is_delete)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;



-- 用户表
create table if not exists user
(
    id           bigint auto_increment comment 'id' primary key,
    userAccount  varchar(256)                           not null comment '账号',
    userPassword varchar(512)                           not null comment '密码',
    userName     varchar(256)                           null comment '用户昵称',
    userAvatar   varchar(1024)                          null comment '用户头像',
    userProfile  varchar(512)                           null comment '用户简介',
    userRole     varchar(256) default 'user'            not null comment '用户角色：user/admin',
    editTime     datetime     default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime   datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userAccount (userAccount),
    INDEX idx_userName (userName)
    ) comment '用户' collate = utf8mb4_unicode_ci;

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

