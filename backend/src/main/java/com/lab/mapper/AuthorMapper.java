package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Author;
import org.apache.ibatis.annotations.Mapper;

/**
 * Author Mapper
 *
 * @author lab
 */
@Mapper
public interface AuthorMapper extends BaseMapper<Author> {
}
