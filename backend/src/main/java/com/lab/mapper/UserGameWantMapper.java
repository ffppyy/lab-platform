package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.UserGameWant;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户想玩游戏 Mapper
 *
 * @author lab
 */
@Mapper
public interface UserGameWantMapper extends BaseMapper<UserGameWant> {
}
