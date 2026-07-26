package com.xr.positiveaiagent.controller;

import com.xr.positiveaiagent.app.AccompanyApp;
import com.xr.positiveaiagent.model.entity.User;
import com.xr.positiveaiagent.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;

@RestController
@RequestMapping("/programming")
public class ProgrammingController {
    @Resource
    private AccompanyApp accompanyApp;

    @Resource
    private UserService userService;

    private User tryLoginUser(HttpServletRequest request) {
        try {
            return userService.getLoginUser(request);
        } catch (Exception e) {
            return null;
        }
    }

    @GetMapping("/chat/sync")
    public String doChatWithLoveAppSync(String message, String chatId, HttpServletRequest request) {
        return accompanyApp.doChat(message, chatId, tryLoginUser(request));
    }

    @GetMapping(value = "/chat/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> doChatWithLoveAppSSE(String message, String chatId, HttpServletRequest request) {
        return accompanyApp.doChatByStream(message, chatId, tryLoginUser(request));
    }

    @GetMapping(value = "/chat/server_sent_event")
    public Flux<ServerSentEvent<String>> doChatWithLoveAppServerSentEvent(String message, String chatId, HttpServletRequest request) {
        return accompanyApp.doChatByStream(message, chatId, tryLoginUser(request))
                .map(chunk -> ServerSentEvent.<String>builder()
                        .data(chunk)
                        .build());
    }

    @GetMapping(value = "/chat/sse_emitter")
    public SseEmitter doChatWithLoveAppServerSseEmitter(String message, String chatId, HttpServletRequest request) {
        SseEmitter sseEmitter = new SseEmitter(180000L);
        accompanyApp.doChatByStream(message, chatId, tryLoginUser(request))
                .subscribe(chunk -> {
                    try {
                        sseEmitter.send(chunk);
                    } catch (IOException e) {
                        sseEmitter.completeWithError(e);
                    }
                }, sseEmitter::completeWithError, sseEmitter::complete);
        return sseEmitter;
    }
}
