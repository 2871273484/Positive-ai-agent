package com.xr.positiveaiagent.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.xr.positiveaiagent.model.entity.User;
import com.xr.positiveaiagent.model.entity.UserTokenUsage;
import org.springframework.ai.chat.metadata.Usage;

/**
 * 用户 Token 用量累计
 */
public interface UserTokenUsageService extends IService<UserTokenUsage> {

    /**
     * 每次模型调用后实时累加 input / output / total tokens
     */
    void increaseUsage(Long userId, String userName, String conversationId,
                       long inputTokens, long outputTokens, long totalTokens);

    /**
     * 从 Spring AI Usage + 登录用户累加
     */
    void increaseFromUsage(User loginUser, String conversationId, Usage usage);

    /**
     * 管理员分页查询 Token 用量
     */
    com.baomidou.mybatisplus.extension.plugins.pagination.Page<UserTokenUsage> pageForAdmin(
            long current, long pageSize, String userName);
}
