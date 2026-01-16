package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.QuoteComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 语录评论Mapper
 *
 * @author lab
 */
@Mapper
public interface QuoteCommentMapper extends BaseMapper<QuoteComment> {

    /**
     * 获取语录的顶级评论（不含回复）
     */
    @Select("SELECT * FROM quote_comment WHERE quote_id = #{quoteId} AND (parent_id IS NULL OR parent_id = 0) ORDER BY created_at DESC")
    List<QuoteComment> getTopLevelComments(@Param("quoteId") Long quoteId);

    /**
     * 获取某条评论的所有回复
     */
    @Select("SELECT * FROM quote_comment WHERE parent_id = #{parentId} ORDER BY created_at ASC")
    List<QuoteComment> getReplies(@Param("parentId") Long parentId);

    /**
     * 统计语录的评论总数
     */
    @Select("SELECT COUNT(*) FROM quote_comment WHERE quote_id = #{quoteId}")
    int countByQuoteId(@Param("quoteId") Long quoteId);

    /**
     * 分页获取用户的评论列表（包含语录内容）
     */
    @Select("SELECT c.*, u.username, u.real_name, up.avatar, q.content as quote_content " +
            "FROM quote_comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "LEFT JOIN user_profile up ON c.user_id = up.user_id " +
            "LEFT JOIN user_quote q ON c.quote_id = q.id " +
            "WHERE c.user_id = #{userId} " +
            "ORDER BY c.created_at DESC " +
            "LIMIT #{offset}, #{pageSize}")
    List<QuoteComment> getUserComments(@Param("userId") Long userId, @Param("offset") int offset, @Param("pageSize") int pageSize);

    /**
     * 统计用户的评论总数
     */
    @Select("SELECT COUNT(*) FROM quote_comment WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    /**
     * 批量获取评论的匿名状态（用于判断被回复用户的显示名称）
     */
    @Select("<script>" +
            "SELECT id, is_anonymous FROM quote_comment WHERE id IN " +
            "<foreach item='id' collection='commentIds' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<QuoteComment> getCommentsAnonymity(@Param("commentIds") List<Long> commentIds);
}
