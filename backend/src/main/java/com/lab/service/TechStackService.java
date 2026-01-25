package com.lab.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.TechStack;

import java.util.List;
import java.util.Map;

/**
 * 技术栈服务接口
 *
 * @author lab
 */
public interface TechStackService extends IService<TechStack> {

    /**
     * 获取用户的技术栈列表
     */
    List<TechStack> getUserTechStacks(Long userId);

    /**
     * 获取用户某分类的技术栈
     */
    List<TechStack> getUserTechStacksByCategory(Long userId, String category);

    /**
     * 获取所有显示的技术栈（用于首页展示）
     */
    List<TechStack> getAllVisibleTechStacks();

    /**
     * 按分类统计
     */
    List<Map<String, Object>> getCategoryStats();
}
