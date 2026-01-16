package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 评论Mapper
 *
 * @author lab
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {

    /**
     * 获取动态的顶级评论（不含回复）
     */
    @Select("SELECT * FROM moment_comment WHERE moment_id = #{momentId} AND (parent_id IS NULL OR parent_id = 0) ORDER BY created_at DESC")
    List<Comment> getTopLevelComments(@Param("momentId") Long momentId);

    /**
     * 获取某条评论的所有回复
     */
    @Select("SELECT * FROM moment_comment WHERE parent_id = #{parentId} ORDER BY created_at ASC")
    List<Comment> getReplies(@Param("parentId") Long parentId);

    /**
     * 统计动态的评论总数
     */
    @Select("SELECT COUNT(*) FROM moment_comment WHERE moment_id = #{momentId}")
    int countByMomentId(@Param("momentId") Long momentId);

    /**
     * 分页获取用户的评论列表（包含动态内容）
     */
    @Select("SELECT c.*, u.username, u.real_name, up.avatar, m.content as moment_content " +
            "FROM moment_comment c " +
            "LEFT JOIN user u ON c.user_id = u.id " +
            "LEFT JOIN user_profile up ON c.user_id = up.user_id " +
            "LEFT JOIN moment m ON c.moment_id = m.id " +
            "WHERE c.user_id = #{userId} " +
            "ORDER BY c.created_at DESC " +
            "LIMIT #{offset}, #{pageSize}")
    List<Comment> getUserComments(@Param("userId") Long userId, @Param("offset") int offset, @Param("pageSize") int pageSize);

    /**
     * 统计用户的评论总数
     */
    @Select("SELECT COUNT(*) FROM moment_comment WHERE user_id = #{userId}")
    int countByUserId(@Param("userId") Long userId);

    /**
     * 批量获取评论的匿名状态（用于判断被回复用户的显示名称）
     */
    @Select("<script>" +
            "SELECT id, is_anonymous FROM moment_comment WHERE id IN " +
            "<foreach item='id' collection='commentIds' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<Comment> getCommentsAnonymity(@Param("commentIds") List<Long> commentIds);
}
