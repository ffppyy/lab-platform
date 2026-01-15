package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.UserTimeline;
import com.lab.mapper.UserTimelineMapper;
import com.lab.service.UserTimelineService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户成长轨迹服务实现
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class UserTimelineServiceImpl extends ServiceImpl<UserTimelineMapper, UserTimeline> implements UserTimelineService {

    @Override
    public List<UserTimeline> getUserTimeline(Long userId) {
        LambdaQueryWrapper<UserTimeline> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserTimeline::getUserId, userId);

        // 按事件日期倒序
        wrapper.orderByDesc(UserTimeline::getEventDate);

        return list(wrapper);
    }

    @Override
    public UserTimeline createUserTimeline(UserTimeline timeline) {
        timeline.setCreatedAt(LocalDateTime.now());

        // 如果没有设置事件日期，默认为今天
        if (timeline.getEventDate() == null) {
            timeline.setEventDate(LocalDateTime.now().toLocalDate());
        }

        boolean success = save(timeline);
        if (!success) {
            throw new RuntimeException("保存成长轨迹失败");
        }

        return timeline;
    }

    @Override
    public boolean deleteUserTimeline(Long userId, Long timelineId) {
        UserTimeline timeline = getById(timelineId);

        // 验证轨迹是否存在
        if (timeline == null) {
            return false;
        }

        // 只有轨迹的主人才能删除
        if (!timeline.getUserId().equals(userId)) {
            return false;
        }

        return removeById(timelineId);
    }
}
