package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.AnonymousFavorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 匿名树洞收藏 Mapper
 *
 * @author lab
 */
@Mapper
public interface AnonymousFavoriteMapper extends BaseMapper<AnonymousFavorite> {
}
