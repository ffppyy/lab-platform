package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.MentorGroup;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.mapper.MentorGroupMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 导师团队服务
 *
 * @author lab
 */
@Service
public class MentorGroupService extends ServiceImpl<MentorGroupMapper, MentorGroup> {

    @Lazy
    @Autowired
    private UserProfileService userProfileService;

    @Autowired
    private UserService userService;

    /**
     * 获取团队成员列表
     *
     * @param groupId 团队ID
     * @return 成员列表（包含用户名等完整信息）
     */
    public List<UserProfile> getGroupMembers(Long groupId) {
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserProfile::getGroupId, groupId);
        List<UserProfile> profiles = userProfileService.list(wrapper);

        // 为每个成员补充用户信息
        List<UserProfile> enrichedProfiles = new ArrayList<>();
        for (UserProfile profile : profiles) {
            User user = userService.getById(profile.getUserId());
            if (user != null) {
                profile.setUsername(user.getUsername());
                profile.setNickname(user.getNickname());
                profile.setRealName(user.getRealName());
                profile.setEmail(user.getEmail());
                profile.setPhone(user.getPhone());
            }
            enrichedProfiles.add(profile);
        }

        return enrichedProfiles;
    }
}
