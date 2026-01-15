package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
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
    @Select("SELECT * FROM comment WHERE moment_id = #{momentId} AND parent_id IS NULL ORDER BY created_at DESC")
    List<Comment> getTopLevelComments(@Param("momentId") Long momentId);

    /**
     * 获取某条评论的所有回复
     */
    @Select("SELECT * FROM comment WHERE parent_id = #{parentId} ORDER BY created_at ASC")
    List<Comment> getReplies(@Param("parentId") Long parentId);
}
