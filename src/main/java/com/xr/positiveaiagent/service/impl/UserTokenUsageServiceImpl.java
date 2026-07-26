package com.xr.positiveaiagent.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.xr.positiveaiagent.mapper.UserTokenUsageMapper;
import com.xr.positiveaiagent.model.entity.User;
import com.xr.positiveaiagent.model.entity.UserTokenUsage;
import com.xr.positiveaiagent.service.UserTokenUsageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.stereotype.Service;

/**
 * Token 累计：关闭 Spring 事务，SqlSession(autoCommit=true) 直接提交
 */
@Slf4j
@Service
public class UserTokenUsageServiceImpl extends ServiceImpl<UserTokenUsageMapper, UserTokenUsage>
        implements UserTokenUsageService {

    @Resource
    private SqlSessionFactory sqlSessionFactory;

    @Override
    public void increaseUsage(Long userId, String userName, String conversationId,
                              long inputTokens, long outputTokens, long totalTokens) {
        if (userId == null || StrUtil.isBlank(userName)) {
            log.warn("跳过 Token 累计：userId 或 userName 为空");
            return;
        }
        long[] normalized = normalizeTokens(inputTokens, outputTokens, totalTokens);
        if (normalized == null) {
            return;
        }
        writeUpsert(userId, userName.trim(), conversationId, normalized[0], normalized[1], normalized[2]);
    }

    @Override
    public void increaseFromUsage(User loginUser, String conversationId, Usage usage) {
        if (loginUser == null || loginUser.getId() == null || usage == null) {
            return;
        }
        String userName = resolveUserName(loginUser);
        if (StrUtil.isBlank(userName)) {
            log.warn("跳过 Token 累计：用户名为空, userId={}", loginUser.getId());
            return;
        }
        long[] normalized = normalizeTokens(
                toLong(usage.getPromptTokens()),
                toLong(usage.getCompletionTokens()),
                toLong(usage.getTotalTokens()));
        if (normalized == null) {
            return;
        }
        writeUpsert(loginUser.getId(), userName, conversationId, normalized[0], normalized[1], normalized[2]);
    }

    private void writeUpsert(Long userId, String userName, String conversationId,
                             long inputTokens, long outputTokens, long totalTokens) {
        // autoCommit=true：不走 Spring 事务，语句执行后立即提交
        try (SqlSession session = sqlSessionFactory.openSession(true)) {
            UserTokenUsageMapper mapper = session.getMapper(UserTokenUsageMapper.class);
            int rows = mapper.upsertIncrease(
                    userId, userName, conversationId, inputTokens, outputTokens, totalTokens);
            log.info("用户 {}({}) Token 直写提交 rows={}, +in={}, +out={}, +total={}, conversationId={}",
                    userName, userId, rows, inputTokens, outputTokens, totalTokens, conversationId);
        } catch (Exception e) {
            log.error("Token 直写失败 userId={}, userName={}: {}", userId, userName, e.getMessage(), e);
        }
    }

    private long[] normalizeTokens(long inputTokens, long outputTokens, long totalTokens) {
        if (inputTokens < 0) {
            inputTokens = 0;
        }
        if (outputTokens < 0) {
            outputTokens = 0;
        }
        if (totalTokens <= 0) {
            totalTokens = inputTokens + outputTokens;
        }
        if (inputTokens == 0 && outputTokens == 0 && totalTokens == 0) {
            return null;
        }
        return new long[]{inputTokens, outputTokens, totalTokens};
    }

    private String resolveUserName(User user) {
        if (StrUtil.isNotBlank(user.getUserName())) {
            return user.getUserName().trim();
        }
        if (StrUtil.isNotBlank(user.getUserAccount())) {
            return user.getUserAccount().trim();
        }
        return null;
    }

    private long toLong(Number n) {
        return n == null ? 0L : n.longValue();
    }

    public UserTokenUsage getByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<UserTokenUsage>()
                .eq(UserTokenUsage::getUserId, userId)
                .last("LIMIT 1"), false);
    }

    @Override
    public com.baomidou.mybatisplus.extension.plugins.pagination.Page<UserTokenUsage> pageForAdmin(
            long current, long pageSize, String userName) {
        LambdaQueryWrapper<UserTokenUsage> wrapper = new LambdaQueryWrapper<>();
        // @TableLogic 会自动追加 is_delete = 0，不要再手动 eq，避免重复条件
        if (StrUtil.isNotBlank(userName)) {
            wrapper.like(UserTokenUsage::getUserName, userName.trim());
        }
        wrapper.orderByDesc(UserTokenUsage::getTotalTokens)
                .orderByDesc(UserTokenUsage::getUpdateTime);
        return page(new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(current, pageSize), wrapper);
    }
}
