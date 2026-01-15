package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.AnonymousPost;
import org.apache.ibatis.annotations.Mapper;

/**
 * 匿名帖子Mapper
 *
 * @author lab
 */
@Mapper
public interface AnonymousPostMapper extends BaseMapper<AnonymousPost> {
}
