package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.AnonymousPost;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

/**
 * 匿名帖子Mapper
 *
 * @author lab
 */
@Mapper
public interface AnonymousPostMapper extends BaseMapper<AnonymousPost> {

    /**
     * 更新赞同数
     */
    @Update("UPDATE anonymous_post SET upvote_count = upvote_count + #{delta} WHERE id = #{postId}")
    int updateUpvoteCount(@Param("postId") Long postId, @Param("delta") int delta);

    /**
     * 更新反对数
     */
    @Update("UPDATE anonymous_post SET downvote_count = downvote_count + #{delta} WHERE id = #{postId}")
    int updateDownvoteCount(@Param("postId") Long postId, @Param("delta") int delta);
}
