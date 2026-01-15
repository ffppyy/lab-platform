package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lab.entity.MomentReaction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 动态表情反应Mapper
 *
 * @author lab
 */
@Mapper
public interface MomentReactionMapper extends BaseMapper<MomentReaction> {

    /**
     * 获取动态的表情反应统计
     */
    @Select("SELECT reaction_type, COUNT(*) as count FROM moment_reaction " +
            "WHERE moment_id = #{momentId} GROUP BY reaction_type")
    List<Map<String, Object>> getReactionStats(Long momentId);

    /**
     * 获取用户对动态的反应
     */
    @Select("SELECT * FROM moment_reaction WHERE moment_id = #{momentId} AND user_id = #{userId}")
    MomentReaction getUserReaction(Long momentId, Long userId);

    /**
     * 获取动态的所有反应
     */
    @Select("SELECT * FROM moment_reaction WHERE moment_id = #{momentId}")
    List<MomentReaction> getMomentReactions(Long momentId);
}
