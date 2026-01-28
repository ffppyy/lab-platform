package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Announcement;
import com.lab.mapper.AnnouncementMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 公告服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class AnnouncementService extends ServiceImpl<AnnouncementMapper, Announcement> {

    /**
     * 获取首页公告列表（已启用的，置顶优先，最新的前N条）
     */
    public List<Announcement> getHomeAnnouncements(int limit) {
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Announcement::getIsEnabled, true)
               .orderByDesc(Announcement::getIsTop)
               .orderByDesc(Announcement::getCreatedAt)
               .last("LIMIT " + limit);
        return list(wrapper);
    }

    /**
     * 分页获取公告列表
     */
    public Page<Announcement> getAnnouncementPage(int page, int size, String type) {
        Page<Announcement> pageObj = new Page<>(page, size);
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();

        if (type != null && !type.isEmpty()) {
            wrapper.eq(Announcement::getType, type);
        }

        wrapper.orderByDesc(Announcement::getIsTop)
               .orderByDesc(Announcement::getCreatedAt);

        return page(pageObj, wrapper);
    }

    /**
     * 创建公告
     */
    public Announcement createAnnouncement(Announcement announcement) {
        save(announcement);
        return announcement;
    }

    /**
     * 更新公告
     */
    public boolean updateAnnouncement(Announcement announcement) {
        return updateById(announcement);
    }

    /**
     * 切换公告状态（启用/禁用）
     */
    public boolean toggleStatus(Long id) {
        Announcement announcement = getById(id);
        if (announcement != null) {
            announcement.setIsEnabled(!announcement.getIsEnabled());
            return updateById(announcement);
        }
        return false;
    }

    /**
     * 切换置顶状态
     */
    public boolean toggleTop(Long id) {
        Announcement announcement = getById(id);
        if (announcement != null) {
            announcement.setIsTop(!announcement.getIsTop());
            return updateById(announcement);
        }
        return false;
    }
}
