package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.TechStack;
import com.lab.mapper.TechStackMapper;
import com.lab.service.TechStackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 技术栈服务实现
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class TechStackServiceImpl extends ServiceImpl<TechStackMapper, TechStack> implements TechStackService {

    private final TechStackMapper techStackMapper;

    @Override
    public List<TechStack> getUserTechStacks(Long userId) {
        QueryWrapper<TechStack> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("is_show", 1)
               .orderByAsc("sort_order");
        return list(wrapper);
    }

    @Override
    public List<TechStack> getUserTechStacksByCategory(Long userId, String category) {
        QueryWrapper<TechStack> wrapper = new QueryWrapper<>();
        wrapper.eq("user_id", userId)
               .eq("is_show", 1);
        if (category != null && !category.isEmpty()) {
            wrapper.eq("category", category);
        }
        wrapper.orderByAsc("sort_order");
        return list(wrapper);
    }

    @Override
    public List<TechStack> getAllVisibleTechStacks() {
        QueryWrapper<TechStack> wrapper = new QueryWrapper<>();
        wrapper.eq("is_show", 1)
               .orderByAsc("sort_order");
        return list(wrapper);
    }

    @Override
    public List<Map<String, Object>> getCategoryStats() {
        return techStackMapper.getCategoryStats();
    }
}
