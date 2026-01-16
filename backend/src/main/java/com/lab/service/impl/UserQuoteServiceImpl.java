package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.UserQuote;
import com.lab.mapper.UserQuoteMapper;
import com.lab.service.UserQuoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户语录服务实现
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class UserQuoteServiceImpl extends ServiceImpl<UserQuoteMapper, UserQuote> implements UserQuoteService {

    @Override
    public List<UserQuote> getUserQuotes(Long userId) {
        LambdaQueryWrapper<UserQuote> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserQuote::getUserId, userId);

        // 按创建时间倒序
        wrapper.orderByDesc(UserQuote::getCreatedAt);

        return list(wrapper);
    }

    @Override
    public UserQuote createUserQuote(UserQuote userQuote) {
        userQuote.setCreatedAt(LocalDateTime.now());

        // 如果没有设置创建者，默认为匿名
        if (userQuote.getCreatedBy() == null) {
            userQuote.setIsAnonymous(1);
        }

        save(userQuote);
        return userQuote;
    }
}
