package com.lab.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lab.entity.UserProfile;

/**
 * 用户资料服务接口
 *
 * @author lab
 */
public interface UserProfileService extends IService<UserProfile> {

    /**
     * 根据用户ID获取资料（包含用户信息和团队信息）
     *
     * @param userId 用户ID
     * @return 用户资料
     */
    UserProfile getByUserId(Long userId);

    /**
     * 更新用户资料
     *
     * @param profile 用户资料
     * @return 是否成功
     */
    boolean updateProfile(UserProfile profile);

    /**
     * 更新用户头像
     *
     * @param userId 用户ID
     * @param avatarUrl 头像URL
     * @return 是否成功
     */
    boolean updateAvatar(Long userId, String avatarUrl);

    /**
     * 增加用户活跃度
     *
     * @param userId 用户ID
     * @param points 增加的分数
     * @return 是否成功
     */
    boolean addActivityPoints(Long userId, Integer points);
}

