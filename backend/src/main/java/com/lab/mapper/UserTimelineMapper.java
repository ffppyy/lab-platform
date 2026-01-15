package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.UserTimeline;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户成长轨迹Mapper
 *
 * @author lab
 */
@Mapper
public interface UserTimelineMapper extends BaseMapper<UserTimeline> {
}
