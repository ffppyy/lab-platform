package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Announcement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 公告Mapper
 *
 * @author lab
 */
@Mapper
public interface AnnouncementMapper extends BaseMapper<Announcement> {
}
