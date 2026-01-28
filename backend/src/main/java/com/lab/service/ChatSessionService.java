package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.ChatSession;
import com.lab.mapper.ChatSessionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI聊天会话服务
 *
 * @author lab
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatSessionService extends ServiceImpl<ChatSessionMapper, ChatSession> {

    /**
     * 获取用户的所有会话（按更新时间倒序）
     */
    public List<ChatSession> getUserSessions(Long userId) {
        return list(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getUserId, userId)
                .orderByDesc(ChatSession::getUpdatedAt));
    }

    /**
     * 获取用户的单个会话
     */
    public ChatSession getSession(Long userId, Long sessionId) {
        return getOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getId, sessionId)
                .eq(ChatSession::getUserId, userId));
    }

    /**
     * 创建新会话
     */
    public ChatSession createSession(Long userId, String title) {
        ChatSession session = new ChatSession();
        session.setUserId(userId);
        session.setTitle(title != null ? title : "新对话");
        session.setMessages("[]");
        save(session);
        return session;
    }

    /**
     * 更新会话
     */
    public boolean updateSession(Long userId, Long sessionId, String title, String messages) {
        ChatSession session = getSession(userId, sessionId);
        if (session == null) {
            return false;
        }
        if (title != null) {
            session.setTitle(title);
        }
        if (messages != null) {
            session.setMessages(messages);
        }
        return updateById(session);
    }

    /**
     * 删除会话
     */
    public boolean deleteSession(Long userId, Long sessionId) {
        return remove(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getId, sessionId)
                .eq(ChatSession::getUserId, userId));
    }
}
