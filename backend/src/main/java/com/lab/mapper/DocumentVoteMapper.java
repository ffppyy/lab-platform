package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.DocumentVote;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

/**
 * 文档投票Mapper
 *
 * @author lab
 */
@Mapper
public interface DocumentVoteMapper extends BaseMapper<DocumentVote> {

    /**
     * 获取用户对文档的投票
     */
    @Select("SELECT * FROM document_vote WHERE document_id = #{documentId} AND user_id = #{userId}")
    DocumentVote getUserVote(Long documentId, Long userId);
}
