package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Moment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 动态Mapper
 *
 * @author lab
 */
@Mapper
public interface MomentMapper extends BaseMapper<Moment> {
}
