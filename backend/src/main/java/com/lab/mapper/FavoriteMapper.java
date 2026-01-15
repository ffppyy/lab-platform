package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Favorite;
import org.apache.ibatis.annotations.Mapper;

/**
 * 收藏Mapper
 *
 * @author lab
 */
@Mapper
public interface FavoriteMapper extends BaseMapper<Favorite> {
}
