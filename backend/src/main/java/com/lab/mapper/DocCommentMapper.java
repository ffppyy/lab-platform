package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.DocComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文档评论Mapper
 *
 * @author lab
 */
@Mapper
public interface DocCommentMapper extends BaseMapper<DocComment> {

    /**
     * 获取文档的所有评论（包含用户信息）
     */
    @Select("SELECT c.*, u.username, u.nickname, u.real_name, up.avatar " +
            "FROM doc_comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "LEFT JOIN user_profile up ON c.user_id = up.user_id " +
            "WHERE c.document_id = #{documentId} " +
            "ORDER BY c.created_at ASC")
    List<DocComment> getDocumentComments(Long documentId);

    /**
     * 分页获取用户的文档评论列表
     */
    @Select("SELECT c.*, u.username, u.nickname, u.real_name, up.avatar, d.title as document_title " +
            "FROM doc_comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "LEFT JOIN user_profile up ON c.user_id = up.user_id " +
            "LEFT JOIN document d ON c.document_id = d.id " +
            "WHERE c.user_id = #{userId} " +
            "ORDER BY c.created_at DESC " +
            "LIMIT #{offset}, #{pageSize}")
    List<DocComment> getUserComments(@Param("userId") Long userId, @Param("offset") int offset, @Param("pageSize") int pageSize);

    /**
     * 统计用户的文档评论总数
     */
    @Select("SELECT COUNT(*) FROM doc_comment WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);
}
