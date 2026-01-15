package com.lab.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.UserQuote;

import java.util.List;

/**
 * 用户语录服务接口
 *
 * @author lab
 */
public interface UserQuoteService extends IService<UserQuote> {

    /**
     * 获取用户的语录列表
     *
     * @param userId 用户ID
     * @param includeHidden 是否包含隐藏内容
     * @return 语录列表
     */
    List<UserQuote> getUserQuotes(Long userId, Boolean includeHidden);

    /**
     * 创建用户语录
     *
     * @param userQuote 语录信息
     * @return 创建的语录
     */
    UserQuote createUserQuote(UserQuote userQuote);

    /**
     * 隐藏用户语录
     *
     * @param userId 用户ID
     * @param quoteId 语录ID
     * @return 是否成功
     */
    boolean hideUserQuote(Long userId, Long quoteId);
}
