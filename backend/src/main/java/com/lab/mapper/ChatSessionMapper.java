package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI聊天会话Mapper
 *
 * @author lab
 */
@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {
}
