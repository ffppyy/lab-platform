package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.DocumentCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 文档分类Mapper
 *
 * @author lab
 */
@Mapper
public interface DocumentCategoryMapper extends BaseMapper<DocumentCategory> {

    /**
     * 获取所有分类及其文档数量
     */
    @Select("SELECT c.*, COUNT(d.id) as document_count " +
            "FROM doc_category c " +
            "LEFT JOIN document d ON c.id = d.category_id AND d.is_public = 1 " +
            "GROUP BY c.id " +
            "ORDER BY c.sort_order ASC, c.id ASC")
    List<DocumentCategory> getCategoriesWithCount();
}
