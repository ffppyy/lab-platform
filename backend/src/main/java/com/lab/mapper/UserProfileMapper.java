package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.UserProfile;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户资料Mapper
 *
 * @author lab
 */
@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfile> {
}
