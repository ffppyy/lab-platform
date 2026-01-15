package com.lab.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.UserTimeline;

import java.util.List;

/**
 * 用户成长轨迹服务接口
 *
 * @author lab
 */
public interface UserTimelineService extends IService<UserTimeline> {

    /**
     * 获取用户成长轨迹
     *
     * @param userId 用户ID
     * @return 成长轨迹列表
     */
    List<UserTimeline> getUserTimeline(Long userId);

    /**
     * 创建用户成长轨迹
     *
     * @param timeline 轨迹信息
     * @return 创建的轨迹
     */
    UserTimeline createUserTimeline(UserTimeline timeline);

    /**
     * 删除用户成长轨迹
     *
     * @param userId 用户ID
     * @param timelineId 轨迹ID
     * @return 是否成功
     */
    boolean deleteUserTimeline(Long userId, Long timelineId);
}
