package com.lab.controller;

import com.lab.common.Result;
import com.lab.dto.ChatMessageDTO;
import com.lab.entity.ChatSession;
import com.lab.service.AiChatService;
import com.lab.service.ChatSessionService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * AI聊天控制器
 */
@Slf4j
@Api(tags = "AI聊天")
@RestController
@RequestMapping("/ai/chat")
@RequiredArgsConstructor
public class AiChatController {

    private final AiChatService aiChatService;
    private final ChatSessionService chatSessionService;

    /**
     * 获取当前登录用户ID
     */
    private Long getCurrentUserId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return (Long) principal;
    }

    /**
     * 流式聊天接口
     */
    @ApiOperation("流式聊天")
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamChat(@RequestBody List<ChatMessageDTO> messages) {
        try {
            log.info("收到AI聊天请求，消息数量: {}", messages != null ? messages.size() : 0);
            if (messages != null) {
                for (ChatMessageDTO msg : messages) {
                    log.info("消息: role={}, content={}", msg.getRole(),
                        msg.getContent() != null ? msg.getContent().substring(0, Math.min(50, msg.getContent().length())) : "null");
                }
            }
            return aiChatService.streamChat(messages);
        } catch (Exception e) {
            log.error("AI聊天接口异常", e);
            SseEmitter emitter = new SseEmitter();
            try {
                emitter.send(SseEmitter.event().data("服务异常: " + e.getMessage()));
                emitter.complete();
            } catch (Exception ex) {
                emitter.completeWithError(ex);
            }
            return emitter;
        }
    }

    /**
     * 非流式聊天接口（备用）
     */
    @ApiOperation("普通聊天")
    @PostMapping("/send")
    public Result<String> chat(@RequestBody List<ChatMessageDTO> messages) {
        log.info("收到普通聊天请求，消息数量: {}", messages.size());
        String response = aiChatService.chat(messages);
        return Result.success(response);
    }

    // ==================== 会话管理接口 ====================

    /**
     * 获取用户的所有会话
     */
    @ApiOperation("获取会话列表")
    @GetMapping("/sessions")
    public Result<List<ChatSession>> getSessions() {
        Long userId = getCurrentUserId();
        List<ChatSession> sessions = chatSessionService.getUserSessions(userId);
        return Result.success(sessions);
    }

    /**
     * 获取单个会话详情
     */
    @ApiOperation("获取会话详情")
    @GetMapping("/sessions/{id}")
    public Result<ChatSession> getSession(@PathVariable Long id) {
        Long userId = getCurrentUserId();
        ChatSession session = chatSessionService.getSession(userId, id);
        if (session == null) {
            return Result.error("会话不存在");
        }
        return Result.success(session);
    }

    /**
     * 创建新会话
     */
    @ApiOperation("创建会话")
    @PostMapping("/sessions")
    public Result<ChatSession> createSession(@RequestBody(required = false) Map<String, String> body) {
        Long userId = getCurrentUserId();
        String title = body != null ? body.get("title") : null;
        ChatSession session = chatSessionService.createSession(userId, title);
        return Result.success(session);
    }

    /**
     * 更新会话
     */
    @ApiOperation("更新会话")
    @PutMapping("/sessions/{id}")
    public Result<Void> updateSession(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Long userId = getCurrentUserId();
        String title = body.get("title");
        String messages = body.get("messages");
        boolean success = chatSessionService.updateSession(userId, id, title, messages);
        if (!success) {
            return Result.error("更新失败");
        }
        return Result.success();
    }

    /**
     * 删除会话
     */
    @ApiOperation("删除会话")
    @DeleteMapping("/sessions/{id}")
    public Result<Void> deleteSession(@PathVariable Long id) {
        Long userId = getCurrentUserId();
        boolean success = chatSessionService.deleteSession(userId, id);
        if (!success) {
            return Result.error("删除失败");
        }
        return Result.success();
    }
}
