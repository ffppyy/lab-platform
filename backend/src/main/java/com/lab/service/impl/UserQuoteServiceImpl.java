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
    public List<UserQuote> getUserQuotes(Long userId, Boolean includeHidden) {
        LambdaQueryWrapper<UserQuote> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserQuote::getUserId, userId);

        // 如果不包含隐藏内容，只查询未隐藏的
        if (!includeHidden) {
            wrapper.eq(UserQuote::getIsHidden, 0);
        }

        // 按创建时间倒序
        wrapper.orderByDesc(UserQuote::getCreatedAt);

        return list(wrapper);
    }

    @Override
    public UserQuote createUserQuote(UserQuote userQuote) {
        userQuote.setCreatedAt(LocalDateTime.now());
        userQuote.setIsHidden(0); // 默认不隐藏

        // 如果没有设置创建者，默认为匿名
        if (userQuote.getCreatedBy() == null) {
            userQuote.setIsAnonymous(1);
        }

        save(userQuote);
        return userQuote;
    }

    @Override
    public boolean hideUserQuote(Long userId, Long quoteId) {
        UserQuote quote = getById(quoteId);

        // 验证语录是否存在
        if (quote == null) {
            return false;
        }

        // 只有语录的主人才能隐藏
        if (!quote.getUserId().equals(userId)) {
            return false;
        }

        // 设置为隐藏
        quote.setIsHidden(1);
        return updateById(quote);
    }
}
