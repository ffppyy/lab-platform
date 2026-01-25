package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Milestone;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 里程碑 Mapper
 *
 * @author lab
 */
@Mapper
public interface MilestoneMapper extends BaseMapper<Milestone> {

    /**
     * 分页查询里程碑（带创建者信息）
     */
    @Select("<script>" +
            "SELECT m.*, u.nickname as creatorName " +
            "FROM milestone m " +
            "LEFT JOIN user u ON m.user_id = u.id " +
            "WHERE 1=1 " +
            "<if test='category != null and category != \"\"'> AND m.category = #{category}</if> " +
            "<if test='year != null'> AND YEAR(m.event_date) = #{year}</if> " +
            "ORDER BY m.event_date DESC, m.sort_order DESC" +
            "</script>")
    IPage<Milestone> selectMilestonePage(Page<Milestone> page,
                                          @Param("category") String category,
                                          @Param("year") Integer year);

    /**
     * 获取所有里程碑（不分页）
     */
    @Select("<script>" +
            "SELECT m.*, u.nickname as creatorName " +
            "FROM milestone m " +
            "LEFT JOIN user u ON m.user_id = u.id " +
            "WHERE 1=1 " +
            "<if test='category != null and category != \"\"'> AND m.category = #{category}</if> " +
            "<if test='year != null'> AND YEAR(m.event_date) = #{year}</if> " +
            "ORDER BY m.event_date DESC, m.sort_order DESC" +
            "</script>")
    List<Milestone> selectAllMilestones(@Param("category") String category,
                                        @Param("year") Integer year);

    /**
     * 获取所有年份
     */
    @Select("SELECT DISTINCT YEAR(event_date) as year FROM milestone ORDER BY year DESC")
    List<Integer> selectAllYears();

    /**
     * 按分类统计里程碑数量
     */
    @Select("SELECT category, COUNT(*) as count FROM milestone GROUP BY category")
    List<Map<String, Object>> countByCategory();

    /**
     * 统计高亮里程碑数量
     */
    @Select("SELECT COUNT(*) FROM milestone WHERE is_highlight = 1")
    int countHighlights();
}
