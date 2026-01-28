package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.Changelog;

import java.util.List;
import java.util.Map;

/**
 * 更新日志服务接口
 *
 * @author lab
 */
public interface ChangelogService extends IService<Changelog> {

    /**
     * 分页查询更新日志
     */
    IPage<Changelog> getChangelogPage(String type, Integer year, Integer pageNum, Integer pageSize);

    /**
     * 获取所有更新日志（不分页）
     */
    List<Changelog> getAllChangelogs(String type, Integer year);

    /**
     * 获取所有年份
     */
    List<Integer> getAllYears();

    /**
     * 按类型统计
     */
    List<Map<String, Object>> getTypeStats();

    /**
     * 统计重大更新数量
     */
    int countMajorUpdates();

    /**
     * 统计更新日志总数
     */
    int countTotal();

    /**
     * 获取最新版本
     */
    Changelog getLatestVersion();
}
