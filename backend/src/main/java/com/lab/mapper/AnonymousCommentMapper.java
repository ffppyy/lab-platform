package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.AnonymousComment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 匿名评论Mapper
 *
 * @author lab
 */
@Mapper
public interface AnonymousCommentMapper extends BaseMapper<AnonymousComment> {

    /**
     * 获取帖子的顶级评论（不含回复）
     */
    @Select("SELECT * FROM anonymous_comment WHERE post_id = #{postId} AND (parent_id IS NULL OR parent_id = 0) ORDER BY created_at DESC")
    List<AnonymousComment> getTopLevelComments(@Param("postId") Long postId);

    /**
     * 获取某条评论的所有回复
     */
    @Select("SELECT * FROM anonymous_comment WHERE parent_id = #{parentId} ORDER BY created_at ASC")
    List<AnonymousComment> getReplies(@Param("parentId") Long parentId);
}
