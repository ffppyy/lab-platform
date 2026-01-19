package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.PostVoteRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 匿名树洞投票记录Mapper
 *
 * @author lab
 */
@Mapper
public interface PostVoteRecordMapper extends BaseMapper<PostVoteRecord> {

    /**
     * 根据帖子ID和用户指纹查询投票记录
     */
    @Select("SELECT * FROM post_vote_record WHERE post_id = #{postId} AND fingerprint = #{fingerprint} LIMIT 1")
    PostVoteRecord findByPostIdAndFingerprint(@Param("postId") Long postId,
                                               @Param("fingerprint") String fingerprint);
}
