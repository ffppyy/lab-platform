package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Document;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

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
            "<if test='keyword != null and keyword != \"\"'>" +
            "AND (title LIKE CONCAT('%', #{keyword}, '%') " +
            "OR content LIKE CONCAT('%', #{keyword}, '%')) " +
            "</if>" +
            "ORDER BY is_top DESC, created_at DESC" +
            "</script>")
    IPage<Document> searchDocuments(Page<Document> page, @Param("keyword") String keyword);

    /**
     * 批量查询文档的评论数量
     */
    @Select("<script>" +
            "SELECT document_id, COUNT(*) as comment_count " +
            "FROM doc_comment " +
            "WHERE document_id IN " +
            "<foreach collection='documentIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "GROUP BY document_id" +
            "</script>")
    List<java.util.Map<String, Object>> getCommentCounts(@Param("documentIds") List<Long> documentIds);
}
