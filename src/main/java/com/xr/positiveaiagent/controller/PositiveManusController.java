package com.xr.positiveaiagent.controller;


import com.xr.positiveaiagent.agent.PositiveManus;
import com.xr.positiveaiagent.model.entity.User;
import com.xr.positiveaiagent.service.UserService;
import com.xr.positiveaiagent.service.UserTokenUsageService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/manus")
public class PositiveManusController {

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel deepSeekChatModel;

    @Resource
    private UserService userService;

    @Resource
    private UserTokenUsageService userTokenUsageService;

    /**
     * 流式调用 PositiveManus 超级智能体
     *
     * @param message 用户问题
     * @param chatId  前端会话 ID（关联 chatmemory / token 统计）
     */
    @GetMapping("/chat")
    public SseEmitter doChatWithManus(@RequestParam String message,
                                      @RequestParam(required = false) String chatId,
                                      HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        PositiveManus positiveManus = new PositiveManus(allTools, deepSeekChatModel);
        positiveManus.setLoginUser(loginUser);
        positiveManus.setConversationId(chatId);
        positiveManus.setUserTokenUsageService(userTokenUsageService);
        return positiveManus.runStream(message);
    }
}
