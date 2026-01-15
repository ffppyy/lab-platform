package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.DocumentVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档版本Mapper
 *
 * @author lab
 */
@Mapper
public interface DocumentVersionMapper extends BaseMapper<DocumentVersion> {
}
