package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.SnowballStats;
import org.apache.ibatis.annotations.Mapper;

/**
 * 打雪仗游戏统计 Mapper
 *
 * @author lab
 */
@Mapper
public interface SnowballStatsMapper extends BaseMapper<SnowballStats> {
}
