package com.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.MentorGroup;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.mapper.UserProfileMapper;
import com.lab.service.MentorGroupService;
import com.lab.service.UserService;
import com.lab.service.UserProfileService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
 * 用户资料服务实现
 *
 * @author lab
 */
@Service
public class UserProfileServiceImpl extends ServiceImpl<UserProfileMapper, UserProfile> implements UserProfileService {

    private final UserService userService;

    @Lazy
    @Autowired
    private MentorGroupService mentorGroupService;

    public UserProfileServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    public UserProfile getByUserId(Long userId) {
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserProfile::getUserId, userId);
        UserProfile profile = getOne(wrapper);

        // 如果资料不存在，创建一个默认的
        if (profile == null) {
            profile = createDefaultProfile(userId);
        }

        // 补充用户信息
        User user = userService.getById(userId);
        if (user != null) {
            profile.setUsername(user.getUsername());
            profile.setNickname(user.getNickname());
            profile.setEmail(user.getEmail());
            profile.setPhone(user.getPhone());
            profile.setRealName(user.getRealName());
        }

        // 补充团队信息
        if (profile.getGroupId() != null) {
            MentorGroup group = mentorGroupService.getById(profile.getGroupId());
            if (group != null) {
                profile.setGroupName(group.getName());
                profile.setMentorId(group.getMentorId());
            }
        }

        return profile;
    }

    /**
     * 创建默认用户资料
     */
    private UserProfile createDefaultProfile(Long userId) {
        UserProfile profile = new UserProfile();
        profile.setUserId(userId);
        profile.setActivityScore(0);
        save(profile);
        return profile;
    }

    @Override
    public boolean updateProfile(UserProfile profile) {
        return updateById(profile);
    }

    @Override
    public boolean updateAvatar(Long userId, String avatarUrl) {
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserProfile::getUserId, userId);
        UserProfile profile = getOne(wrapper);

        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setAvatar(avatarUrl);
            return save(profile);
        } else {
            profile.setAvatar(avatarUrl);
            return updateById(profile);
        }
    }

    @Override
    public boolean addActivityPoints(Long userId, Integer points) {
        if (points == null || points <= 0) {
            return false;
        }

        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserProfile::getUserId, userId);
        UserProfile profile = getOne(wrapper);

        if (profile == null) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setActivityScore(points);
            return save(profile);
        } else {
            Integer currentScore = profile.getActivityScore();
            if (currentScore == null) {
                currentScore = 0;
            }
            profile.setActivityScore(currentScore + points);
            return updateById(profile);
        }
    }
}
