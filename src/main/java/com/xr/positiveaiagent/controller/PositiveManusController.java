package com.xr.positiveaiagent.controller;


import com.xr.positiveaiagent.agent.PositiveManus;
import com.xr.positiveaiagent.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/manus")
public class PositiveManusController {

    @Resource
    private ToolCallback[] allTools;

    @Resource
    private ChatModel dashscopeChatModel;

    @Resource
    private UserService userService;
    /**
     * 流式调用 PositiveManus 超级智能体
     *
     * @param message
     * @return
     */
    @GetMapping("/chat")
    public SseEmitter doChatWithManus(String message, HttpServletRequest request) {
        userService.getLoginUser(request);
        PositiveManus positiveManus = new PositiveManus(allTools, dashscopeChatModel);
        return positiveManus.runStream(message);
    }
}
