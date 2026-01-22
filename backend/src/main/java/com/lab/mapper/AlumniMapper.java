package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Alumni;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

/**
 * 校友信息Mapper
 *
 * @author lab
 */
@Mapper
public interface AlumniMapper extends BaseMapper<Alumni> {

    /**
     * 分页查询校友列表(带企业和导师信息)
     */
    @Select("<script>" +
            "SELECT a.*, " +
            "c.name as company_name, c.logo as company_logo, c.industry as company_industry, " +
            "mg.name as group_name, " +
            "u.nickname as mentor_name " +
            "FROM alumni a " +
            "LEFT JOIN company c ON a.company_id = c.id " +
            "LEFT JOIN mentor_group mg ON a.group_id = mg.id " +
            "LEFT JOIN user u ON mg.mentor_id = u.id " +
            "WHERE a.is_public = 1 " +
            "<if test='graduationYear != null'> AND a.graduation_year = #{graduationYear}</if>" +
            "<if test='companyId != null'> AND a.company_id = #{companyId}</if>" +
            "<if test='destinationType != null'> AND a.destination_type = #{destinationType}</if>" +
            "<if test='highestDegree != null'> AND a.highest_degree = #{highestDegree}</if>" +
            "<if test='groupId != null'> AND a.group_id = #{groupId}</if>" +
            "<if test='keyword != null and keyword != \"\"'> AND (a.name LIKE CONCAT('%',#{keyword},'%') OR a.company_name LIKE CONCAT('%',#{keyword},'%'))</if>" +
            "ORDER BY a.is_featured DESC, a.graduation_year DESC, a.sort_order DESC " +
            "</script>")
    @Results({
            @Result(column = "company_logo", property = "company.logo"),
            @Result(column = "company_industry", property = "company.industry")
    })
    IPage<Alumni> selectAlumniPage(Page<Alumni> page,
                                   @Param("graduationYear") Integer graduationYear,
                                   @Param("companyId") Long companyId,
                                   @Param("destinationType") String destinationType,
                                   @Param("highestDegree") String highestDegree,
                                   @Param("groupId") Long groupId,
                                   @Param("keyword") String keyword);

    /**
     * 获取校友详情(带完整关联信息)
     */
    @Select("SELECT a.*, " +
            "mg.name as group_name, " +
            "u.nickname as mentor_name " +
            "FROM alumni a " +
            "LEFT JOIN mentor_group mg ON a.group_id = mg.id " +
            "LEFT JOIN user u ON mg.mentor_id = u.id " +
            "WHERE a.id = #{id}")
    Alumni selectAlumniDetail(@Param("id") Long id);

    /**
     * 获取精选校友
     */
    @Select("SELECT a.*, c.logo as company_logo " +
            "FROM alumni a " +
            "LEFT JOIN company c ON a.company_id = c.id " +
            "WHERE a.is_public = 1 AND a.is_featured = 1 " +
            "ORDER BY a.sort_order DESC " +
            "LIMIT #{limit}")
    List<Alumni> selectFeaturedAlumni(@Param("limit") int limit);

    /**
     * 按毕业年份统计
     */
    @Select("SELECT graduation_year as year, COUNT(*) as count " +
            "FROM alumni " +
            "WHERE is_public = 1 AND graduation_year IS NOT NULL " +
            "GROUP BY graduation_year " +
            "ORDER BY graduation_year DESC")
    List<Map<String, Object>> countByGraduationYear();

    /**
     * 按去向类型统计
     */
    @Select("SELECT destination_type as type, COUNT(*) as count " +
            "FROM alumni " +
            "WHERE is_public = 1 " +
            "GROUP BY destination_type")
    List<Map<String, Object>> countByDestinationType();

    /**
     * 按企业统计
     */
    @Select("SELECT c.id, c.name, c.logo, COUNT(a.id) as count " +
            "FROM alumni a " +
            "JOIN company c ON a.company_id = c.id " +
            "WHERE a.is_public = 1 " +
            "GROUP BY c.id " +
            "ORDER BY count DESC " +
            "LIMIT #{limit}")
    List<Map<String, Object>> countByCompany(@Param("limit") int limit);

    /**
     * 按学历统计
     */
    @Select("SELECT highest_degree as degree, COUNT(*) as count " +
            "FROM alumni " +
            "WHERE is_public = 1 " +
            "GROUP BY highest_degree")
    List<Map<String, Object>> countByDegree();

    /**
     * 增加浏览次数
     */
    @Update("UPDATE alumni SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);

    /**
     * 按工作地点统计（用于地图展示）
     */
    @Select("SELECT work_location as location, COUNT(*) as count " +
            "FROM alumni " +
            "WHERE is_public = 1 AND work_location IS NOT NULL AND work_location != '' " +
            "GROUP BY work_location " +
            "ORDER BY count DESC")
    List<Map<String, Object>> countByLocation();
}
