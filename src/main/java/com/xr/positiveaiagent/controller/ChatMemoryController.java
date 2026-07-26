package com.xr.positiveaiagent.controller;

import com.xr.positiveaiagent.common.BaseResponse;
import com.xr.positiveaiagent.common.ResultUtils;
import com.xr.positiveaiagent.exception.ErrorCode;
import com.xr.positiveaiagent.exception.ThrowUtils;
import com.xr.positiveaiagent.model.dto.chat.ChatMemoryAppendRequest;
import com.xr.positiveaiagent.model.entity.User;
import com.xr.positiveaiagent.service.ChatMemoryService;
import com.xr.positiveaiagent.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 对话历史持久化（chatmemory）
 * 仅追加写入；前端清空对话不会删除库中记录
 */
@RestController
@RequestMapping("/chat-memory")
public class ChatMemoryController {

    @Resource
    private ChatMemoryService chatMemoryService;

    @Resource
    private UserService userService;

    /**
     * 追加保存当前登录用户的对话消息
     */
    @PostMapping("/append")
    public BaseResponse<Integer> appendMessages(@RequestBody ChatMemoryAppendRequest request,
                                                HttpServletRequest httpRequest) {
        User loginUser = userService.getLoginUser(httpRequest);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求体不能为空");
        ThrowUtils.throwIf(request.getConversationId() == null || request.getConversationId().isBlank(),
                ErrorCode.PARAMS_ERROR, "conversationId 不能为空");
        ThrowUtils.throwIf(request.getMessages() == null || request.getMessages().isEmpty(),
                ErrorCode.PARAMS_ERROR, "messages 不能为空");

        int saved = chatMemoryService.appendUserConversationMessages(loginUser.getId(), request);
        return ResultUtils.success(saved);
    }

    /**
     * 更新当前会话最后一条消息（流式输出过程中）
     */
    @PostMapping("/update-last")
    public BaseResponse<Boolean> updateLast(@RequestBody ChatMemoryAppendRequest request,
                                            HttpServletRequest httpRequest) {
        User loginUser = userService.getLoginUser(httpRequest);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(request == null || request.getConversationId() == null
                        || request.getConversationId().isBlank()
                        || request.getMessages() == null || request.getMessages().isEmpty(),
                ErrorCode.PARAMS_ERROR);

        boolean ok = chatMemoryService.updateLastMessage(
                loginUser.getId(),
                request.getConversationId(),
                request.getMessages().get(0));
        return ResultUtils.success(ok);
    }
}
