package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.mapper.UserMapper;
import com.lab.mapper.UserProfileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 用户服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class UserService extends ServiceImpl<UserMapper, User> {

    private final BCryptPasswordEncoder passwordEncoder;
    private final UserProfileMapper userProfileMapper;

    /**
     * 根据用户名查询用户
     */
    public User getByUsername(String username) {
        return getOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username));
    }

    /**
     * 创建用户
     */
    public boolean createUser(User user) {
        // 加密密码
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return save(user);
    }

    /**
     * 按用户类型统计数量
     * type: master(硕士), phd(博士), teacher(教师), postdoc(博士后)
     */
    public long countByType(String type) {
        // 根据grade字段进行分类统计
        // grade字段可能包含：硕士、博士、教师、博士后等
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();

        switch (type) {
            case "master":
                wrapper.like(UserProfile::getGrade, "硕士")
                       .or().like(UserProfile::getGrade, "研一")
                       .or().like(UserProfile::getGrade, "研二")
                       .or().like(UserProfile::getGrade, "研三");
                break;
            case "phd":
                wrapper.like(UserProfile::getGrade, "博士")
                       .and(w -> w.notLike(UserProfile::getGrade, "博士后"));
                break;
            case "teacher":
                wrapper.like(UserProfile::getGrade, "教师")
                       .or().like(UserProfile::getGrade, "导师")
                       .or().like(UserProfile::getGrade, "教授")
                       .or().like(UserProfile::getGrade, "副教授")
                       .or().like(UserProfile::getGrade, "讲师");
                break;
            case "postdoc":
                wrapper.like(UserProfile::getGrade, "博士后");
                break;
            default:
                return 0;
        }

        return userProfileMapper.selectCount(wrapper);
    }
}
