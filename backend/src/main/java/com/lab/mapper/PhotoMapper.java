package com.lab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lab.entity.Photo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 照片 Mapper
 *
 * @author lab
 */
@Mapper
public interface PhotoMapper extends BaseMapper<Photo> {

    /**
     * 分页查询照片（带上传者信息）
     */
    @Select("<script>" +
            "SELECT p.*, u.nickname as uploaderName, up.avatar as uploaderAvatar " +
            "FROM photo p " +
            "LEFT JOIN user u ON p.user_id = u.id " +
            "LEFT JOIN user_profile up ON p.user_id = up.user_id " +
            "WHERE 1=1 " +
            "<if test='category != null and category != \"\"'> AND p.category = #{category}</if> " +
            "ORDER BY p.photo_date DESC, p.created_at DESC" +
            "</script>")
    IPage<Photo> selectPhotoPage(Page<Photo> page, @Param("category") String category);

    /**
     * 按分类统计照片数量
     */
    @Select("SELECT category, COUNT(*) as count FROM photo GROUP BY category")
    java.util.List<java.util.Map<String, Object>> countByCategory();

    /**
     * 统计照片总数
     */
    @Select("SELECT COUNT(*) FROM photo")
    int countTotal();
}
