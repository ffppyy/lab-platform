package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.Music;
import org.apache.ibatis.annotations.Mapper;

/**
 * 音乐Mapper
 *
 * @author lab
 */
@Mapper
public interface MusicMapper extends BaseMapper<Music> {
}
