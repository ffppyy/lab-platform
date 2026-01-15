package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.DocFavorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文档收藏Mapper
 *
 * @author lab
 */
@Mapper
public interface DocFavoriteMapper extends BaseMapper<DocFavorite> {
}
