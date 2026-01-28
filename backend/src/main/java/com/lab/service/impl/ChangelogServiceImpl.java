package com.lab.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Changelog;
import com.lab.mapper.ChangelogMapper;
import com.lab.service.ChangelogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 更新日志服务实现
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class ChangelogServiceImpl extends ServiceImpl<ChangelogMapper, Changelog> implements ChangelogService {

    private final ChangelogMapper changelogMapper;

    @Override
    public IPage<Changelog> getChangelogPage(String type, Integer year, Integer pageNum, Integer pageSize) {
        Page<Changelog> page = new Page<>(pageNum, pageSize);
        return changelogMapper.selectChangelogPage(page, type, year);
    }

    @Override
    public List<Changelog> getAllChangelogs(String type, Integer year) {
        return changelogMapper.selectAllChangelogs(type, year);
    }

    @Override
    public List<Integer> getAllYears() {
        return changelogMapper.selectAllYears();
    }

    @Override
    public List<Map<String, Object>> getTypeStats() {
        return changelogMapper.countByType();
    }

    @Override
    public int countMajorUpdates() {
        return changelogMapper.countMajorUpdates();
    }

    @Override
    public int countTotal() {
        return Math.toIntExact(count());
    }

    @Override
    public Changelog getLatestVersion() {
        return changelogMapper.selectLatestVersion();
    }
}
