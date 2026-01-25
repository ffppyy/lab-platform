package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.ResourceLink;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 资源链接Mapper
 */
@Mapper
public interface ResourceLinkMapper extends BaseMapper<ResourceLink> {

    /**
     * 获取所有已通过的链接（带分类信息）
     */
    @Select("SELECT l.*, c.name as category_name, c.icon as category_icon, c.color as category_color " +
            "FROM resource_link l " +
            "LEFT JOIN resource_link_category c ON l.category_id = c.id " +
            "WHERE l.status = 1 " +
            "ORDER BY l.is_featured DESC, l.sort_order ASC, l.created_at DESC")
    List<ResourceLink> selectAllApproved();

    /**
     * 按分类获取链接
     */
    @Select("SELECT l.*, c.name as category_name, c.icon as category_icon, c.color as category_color " +
            "FROM resource_link l " +
            "LEFT JOIN resource_link_category c ON l.category_id = c.id " +
            "WHERE l.status = 1 AND l.category_id = #{categoryId} " +
            "ORDER BY l.is_featured DESC, l.sort_order ASC, l.created_at DESC")
    List<ResourceLink> selectByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 搜索链接
     */
    @Select("SELECT l.*, c.name as category_name, c.icon as category_icon, c.color as category_color " +
            "FROM resource_link l " +
            "LEFT JOIN resource_link_category c ON l.category_id = c.id " +
            "WHERE l.status = 1 AND (l.title LIKE CONCAT('%', #{keyword}, '%') OR l.description LIKE CONCAT('%', #{keyword}, '%')) " +
            "ORDER BY l.is_featured DESC, l.sort_order ASC")
    List<ResourceLink> searchLinks(@Param("keyword") String keyword);

    /**
     * 获取用户提交的链接
     */
    @Select("SELECT l.*, c.name as category_name, c.icon as category_icon, c.color as category_color " +
            "FROM resource_link l " +
            "LEFT JOIN resource_link_category c ON l.category_id = c.id " +
            "WHERE l.user_id = #{userId} " +
            "ORDER BY l.created_at DESC")
    List<ResourceLink> selectByUserId(@Param("userId") Long userId);

    /**
     * 获取待审核的链接（管理员用）
     */
    @Select("SELECT l.*, c.name as category_name, c.icon as category_icon, c.color as category_color, " +
            "u.nickname as submitter_name " +
            "FROM resource_link l " +
            "LEFT JOIN resource_link_category c ON l.category_id = c.id " +
            "LEFT JOIN user u ON l.user_id = u.id " +
            "WHERE l.status = 0 " +
            "ORDER BY l.created_at ASC")
    List<ResourceLink> selectPending();

    /**
     * 增加点击次数
     */
    @Update("UPDATE resource_link SET click_count = click_count + 1 WHERE id = #{id}")
    int incrementClickCount(@Param("id") Long id);
}
