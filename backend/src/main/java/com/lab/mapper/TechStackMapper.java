package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.TechStack;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 技术栈Mapper
 *
 * @author lab
 */
@Mapper
public interface TechStackMapper extends BaseMapper<TechStack> {

    /**
     * 按分类统计技术栈数量
     */
    @Select("SELECT category, COUNT(*) as count FROM tech_stack WHERE is_show = 1 GROUP BY category")
    List<Map<String, Object>> getCategoryStats();
}
