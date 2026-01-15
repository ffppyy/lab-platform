package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.UserQuote;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户语录Mapper
 *
 * @author lab
 */
@Mapper
public interface UserQuoteMapper extends BaseMapper<UserQuote> {
}
