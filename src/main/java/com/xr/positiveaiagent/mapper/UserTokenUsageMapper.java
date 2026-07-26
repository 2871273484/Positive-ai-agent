package com.xr.positiveaiagent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xr.positiveaiagent.model.entity.UserTokenUsage;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserTokenUsageMapper extends BaseMapper<UserTokenUsage> {

    /**
     * 首次插入或按 user_id 累加 tokens（保证一定落库）
     */
    @Insert("""
            INSERT INTO user_token_usage
                (user_id, user_name, conversation_id, input_tokens, output_tokens, total_tokens,
                 call_count, create_time, update_time, is_delete)
            VALUES
                (#{userId}, #{userName}, #{conversationId}, #{inputTokens}, #{outputTokens}, #{totalTokens},
                 1, NOW(), NOW(), 0)
            ON DUPLICATE KEY UPDATE
                input_tokens = input_tokens + VALUES(input_tokens),
                output_tokens = output_tokens + VALUES(output_tokens),
                total_tokens = total_tokens + VALUES(total_tokens),
                call_count = call_count + 1,
                user_name = VALUES(user_name),
                conversation_id = VALUES(conversation_id),
                update_time = NOW(),
                is_delete = 0
            """)
    int upsertIncrease(@Param("userId") Long userId,
                       @Param("userName") String userName,
                       @Param("conversationId") String conversationId,
                       @Param("inputTokens") long inputTokens,
                       @Param("outputTokens") long outputTokens,
                       @Param("totalTokens") long totalTokens);
}
