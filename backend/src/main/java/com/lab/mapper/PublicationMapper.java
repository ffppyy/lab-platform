package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Publication;
import org.apache.ibatis.annotations.Mapper;

/**
 * 论文/成果Mapper
 *
 * @author lab
 */
@Mapper
public interface PublicationMapper extends BaseMapper<Publication> {
}
