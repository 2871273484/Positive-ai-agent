package com.xr.positiveaiagent.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户对话 Token 累计用量
 * 表字段为下划线命名，需显式映射（本项目未全局开启驼峰转换，user 表为驼峰列名）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_token_usage")
public class UserTokenUsage implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 关联 user.id */
    @TableField("user_id")
    private Long userId;

    /** 用户名（必填） */
    @TableField("user_name")
    private String userName;

    /** 关联 chatmemory.conversation_id（最近一次会话） */
    @TableField("conversation_id")
    private String conversationId;

    @TableField("input_tokens")
    private Long inputTokens;

    @TableField("output_tokens")
    private Long outputTokens;

    @TableField("total_tokens")
    private Long totalTokens;

    /** 累计调用次数 */
    @TableField("call_count")
    private Integer callCount;

    @TableField("create_time")
    private Date createTime;

    @TableField("update_time")
    private Date updateTime;

    @TableLogic
    @TableField("is_delete")
    private Integer isDelete;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
