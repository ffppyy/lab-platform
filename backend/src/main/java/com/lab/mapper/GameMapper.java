package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Game;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface GameMapper extends BaseMapper<Game> {

    @Select("<script>" +
            "SELECT g.*, u.nickname as creatorName, up.avatar as creatorAvatar, ou.nickname as ownerName " +
            "FROM game g " +
            "LEFT JOIN user u ON g.created_by = u.id " +
            "LEFT JOIN user_profile up ON g.created_by = up.user_id " +
            "LEFT JOIN user ou ON g.owner_user_id = ou.id " +
            "WHERE 1=1 " +
            "<if test='type != null and type != \"\"'> AND g.type = #{type}</if> " +
            "<if test='ownedByLab != null'> AND g.owned_by_lab = #{ownedByLab}</if> " +
            "<if test='keyword != null and keyword != \"\"'> AND (g.name LIKE CONCAT('%',#{keyword},'%') OR g.tags LIKE CONCAT('%',#{keyword},'%'))</if> " +
            "ORDER BY g.want_play_count DESC, g.created_at DESC" +
            "</script>")
    IPage<Game> selectGamePage(Page<Game> page,
                               @Param("type") String type,
                               @Param("ownedByLab") Integer ownedByLab,
                               @Param("keyword") String keyword);

    @Select("SELECT g.*, u.nickname as creatorName, up.avatar as creatorAvatar, ou.nickname as ownerName " +
            "FROM game g " +
            "LEFT JOIN user u ON g.created_by = u.id " +
            "LEFT JOIN user_profile up ON g.created_by = up.user_id " +
            "LEFT JOIN user ou ON g.owner_user_id = ou.id " +
            "WHERE g.id = #{id}")
    Game selectGameDetail(@Param("id") Long id);

    @Update("UPDATE game SET want_play_count = want_play_count + 1 WHERE id = #{id}")
    int incrementWantPlayCount(@Param("id") Long id);

    @Update("UPDATE game SET want_play_count = GREATEST(want_play_count - 1, 0) WHERE id = #{id}")
    int decrementWantPlayCount(@Param("id") Long id);

    @Select("SELECT u.id, u.nickname, up.avatar " +
            "FROM user_game_want ugw " +
            "JOIN user u ON ugw.user_id = u.id " +
            "LEFT JOIN user_profile up ON u.id = up.user_id " +
            "WHERE ugw.game_id = #{gameId}")
    List<Map<String, Object>> selectWantPlayUsers(@Param("gameId") Long gameId);
}
