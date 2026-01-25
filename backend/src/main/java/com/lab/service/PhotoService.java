package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.Photo;

import java.util.List;
import java.util.Map;

/**
 * 照片服务接口
 *
 * @author lab
 */
public interface PhotoService extends IService<Photo> {

    /**
     * 分页查询照片
     */
    IPage<Photo> getPhotoPage(String category, Integer pageNum, Integer pageSize);

    /**
     * 按分类统计
     */
    List<Map<String, Object>> getCategoryStats();

    /**
     * 统计照片总数
     */
    int countTotal();

    /**
     * 增加查看次数
     */
    void incrementViewCount(Long photoId);
}
