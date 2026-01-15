package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Document;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 文档Mapper
 *
 * @author lab
 */
@Mapper
public interface DocumentMapper extends BaseMapper<Document> {

    /**
     * 全文搜索文档
     */
    @Select("<script>" +
            "SELECT * FROM document " +
            "WHERE is_public = 1 " +
            "AND <if test='keyword != null and keyword != \"\"'>" +
            "MATCH(title, content) AGAINST('${keyword}' IN NATURAL LANGUAGE MODE) " +
            "</if>" +
            "ORDER BY is_top DESC, created_at DESC" +
            "</script>")
    IPage<Document> searchDocuments(Page<Document> page, @Param("keyword") String keyword);
}
