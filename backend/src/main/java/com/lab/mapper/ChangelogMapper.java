package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Changelog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 更新日志 Mapper
 *
 * @author lab
 */
@Mapper
public interface ChangelogMapper extends BaseMapper<Changelog> {

    /**
     * 分页查询更新日志（带创建者信息）
     */
    @Select("<script>" +
            "SELECT c.*, u.nickname as creatorName, up.avatar as creatorAvatar " +
            "FROM changelog c " +
            "LEFT JOIN user u ON c.created_by = u.id " +
            "LEFT JOIN user_profile up ON c.created_by = up.user_id " +
            "WHERE 1=1 " +
            "<if test='type != null and type != \"\"'> AND c.type = #{type}</if> " +
            "<if test='year != null'> AND YEAR(c.release_date) = #{year}</if> " +
            "ORDER BY c.release_date DESC, c.id DESC" +
            "</script>")
    IPage<Changelog> selectChangelogPage(Page<Changelog> page,
                                          @Param("type") String type,
                                          @Param("year") Integer year);

    /**
     * 获取所有更新日志（不分页）
     */
    @Select("<script>" +
            "SELECT c.*, u.nickname as creatorName, up.avatar as creatorAvatar " +
            "FROM changelog c " +
            "LEFT JOIN user u ON c.created_by = u.id " +
            "LEFT JOIN user_profile up ON c.created_by = up.user_id " +
            "WHERE 1=1 " +
            "<if test='type != null and type != \"\"'> AND c.type = #{type}</if> " +
            "<if test='year != null'> AND YEAR(c.release_date) = #{year}</if> " +
            "ORDER BY c.release_date DESC, c.id DESC" +
            "</script>")
    List<Changelog> selectAllChangelogs(@Param("type") String type,
                                        @Param("year") Integer year);

    /**
     * 获取所有年份
     */
    @Select("SELECT DISTINCT YEAR(release_date) as year FROM changelog ORDER BY year DESC")
    List<Integer> selectAllYears();

    /**
     * 按类型统计
     */
    @Select("SELECT type, COUNT(*) as count FROM changelog GROUP BY type")
    List<Map<String, Object>> countByType();

    /**
     * 统计重大更新数量
     */
    @Select("SELECT COUNT(*) FROM changelog WHERE is_major = 1")
    int countMajorUpdates();

    /**
     * 获取最新版本
     */
    @Select("SELECT * FROM changelog ORDER BY release_date DESC, id DESC LIMIT 1")
    Changelog selectLatestVersion();
}
