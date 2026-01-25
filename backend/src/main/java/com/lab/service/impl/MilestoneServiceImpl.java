package com.lab.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Milestone;
import com.lab.mapper.MilestoneMapper;
import com.lab.service.MilestoneService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 里程碑服务实现
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class MilestoneServiceImpl extends ServiceImpl<MilestoneMapper, Milestone> implements MilestoneService {

    private final MilestoneMapper milestoneMapper;

    @Override
    public IPage<Milestone> getMilestonePage(String category, Integer year, Integer pageNum, Integer pageSize) {
        Page<Milestone> page = new Page<>(pageNum, pageSize);
        return milestoneMapper.selectMilestonePage(page, category, year);
    }

    @Override
    public List<Milestone> getAllMilestones(String category, Integer year) {
        return milestoneMapper.selectAllMilestones(category, year);
    }

    @Override
    public List<Integer> getAllYears() {
        return milestoneMapper.selectAllYears();
    }

    @Override
    public List<Map<String, Object>> getCategoryStats() {
        return milestoneMapper.countByCategory();
    }

    @Override
    public int countHighlights() {
        return milestoneMapper.countHighlights();
    }

    @Override
    public int countTotal() {
        return Math.toIntExact(count());
    }
}
