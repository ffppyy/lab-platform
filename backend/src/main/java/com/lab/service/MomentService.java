package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Moment;
import com.lab.mapper.MomentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 动态服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class MomentService extends ServiceImpl<MomentMapper, Moment> {

    /**
     * 获取时间线
     */
    public IPage<Moment> getTimeline(Integer pageNum, Integer pageSize) {
        Page<Moment> page = new Page<>(pageNum, pageSize);
        return lambdaQuery()
                .orderByDesc(Moment::getIsPinned)
                .orderByDesc(Moment::getCreatedAt)
                .page(page);
    }

    /**
     * 获取用户动态
     */
    public IPage<Moment> getUserMoments(Long userId, Integer pageNum, Integer pageSize) {
        Page<Moment> page = new Page<>(pageNum, pageSize);
        return lambdaQuery()
                .eq(Moment::getUserId, userId)
                .orderByDesc(Moment::getCreatedAt)
                .page(page);
    }

    /**
     * 获取话题动态
     */
    public IPage<Moment> getTopicMoments(String topic, Integer pageNum, Integer pageSize) {
        Page<Moment> page = new Page<>(pageNum, pageSize);
        return lambdaQuery()
                .eq(Moment::getTopic, topic)
                .orderByDesc(Moment::getCreatedAt)
                .page(page);
    }
}
