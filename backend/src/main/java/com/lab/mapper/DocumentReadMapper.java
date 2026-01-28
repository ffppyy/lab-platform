package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.DocumentRead;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文档阅读记录Mapper
 *
 * @author lab
 */
@Mapper
public interface DocumentReadMapper extends BaseMapper<DocumentRead> {

    /**
     * 获取用户已读的文档ID列表
     */
    @Select("SELECT document_id FROM document_read WHERE user_id = #{userId}")
    List<Long> getReadDocumentIds(@Param("userId") Long userId);

    /**
     * 批量获取用户已读的文档ID
     */
    @Select("<script>" +
            "SELECT document_id FROM document_read " +
            "WHERE user_id = #{userId} " +
            "AND document_id IN " +
            "<foreach collection='documentIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    List<Long> getReadDocumentIdsByList(@Param("userId") Long userId, @Param("documentIds") List<Long> documentIds);
}
