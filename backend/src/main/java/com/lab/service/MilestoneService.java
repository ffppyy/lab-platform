package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.Milestone;

import java.util.List;
import java.util.Map;

/**
 * 里程碑服务接口
 *
 * @author lab
 */
public interface MilestoneService extends IService<Milestone> {

    /**
     * 分页查询里程碑
     */
    IPage<Milestone> getMilestonePage(String category, Integer year, Integer pageNum, Integer pageSize);

    /**
     * 获取所有里程碑（不分页）
     */
    List<Milestone> getAllMilestones(String category, Integer year);

    /**
     * 获取所有年份
     */
    List<Integer> getAllYears();

    /**
     * 按分类统计
     */
    List<Map<String, Object>> getCategoryStats();

    /**
     * 统计高亮数量
     */
    int countHighlights();

    /**
     * 统计里程碑总数
     */
    int countTotal();
}
