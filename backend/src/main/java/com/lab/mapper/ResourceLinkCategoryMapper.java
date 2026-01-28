package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.ResourceLinkCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 资源链接分类Mapper
 */
@Mapper
public interface ResourceLinkCategoryMapper extends BaseMapper<ResourceLinkCategory> {

    /**
     * 获取所有分类及其链接数量
     */
    @Select("SELECT c.*, COUNT(l.id) as link_count " +
            "FROM resource_link_category c " +
            "LEFT JOIN resource_link l ON c.id = l.category_id AND l.status = 1 " +
            "GROUP BY c.id " +
            "ORDER BY c.sort_order ASC")
    List<ResourceLinkCategory> selectAllWithCount();
}
