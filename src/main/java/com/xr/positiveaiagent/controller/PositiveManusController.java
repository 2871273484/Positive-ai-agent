package com.xr.positiveaiagent.controller;

import com.xr.positiveaiagent.agent.PositiveManus;
import com.xr.positiveaiagent.app.LoveApp;
import com.xr.positiveaiagent.service.UserService;
import jakarta.annotation.Resource;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/ai")
public class PositiveManusController {
    @Resource
    private UserService userService;

    @Resource
    private LoveApp loveApp;

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel ollamaChatModel;

    @Resource
    private ToolCallbackProvider myToolCallbackProvider;

    /**
     * 流式调用 Manus 超级智能体
     *
     * @param message
     * @return
     */
    @GetMapping("/manus/chat")
    public SseEmitter doChatWithManus(String message) {
//        userService.getLoginUser(request);
        PositiveManus positiveManus = new PositiveManus(myToolCallbackProvider, ollamaChatModel, allTools);
        return positiveManus.runStream(message);
    }
}
