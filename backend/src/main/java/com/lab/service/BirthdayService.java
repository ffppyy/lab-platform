package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.BirthdayWish;
import com.lab.entity.User;
import com.lab.entity.UserBirthday;
import com.lab.entity.UserProfile;
import com.lab.mapper.BirthdayWishMapper;
import com.lab.mapper.UserProfileMapper;
import com.lab.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 生日祝福服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class BirthdayService extends ServiceImpl<BirthdayWishMapper, BirthdayWish> {

    private final UserProfileMapper userProfileMapper;
    private final UserService userService;
    private final UserProfileService userProfileService;

    /**
     * 检查指定用户今天是否生日
     */
    public boolean isTodayBirthday(Long userId) {
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserProfile::getUserId, userId);
        UserProfile profile = userProfileService.getOne(wrapper);

        if (profile == null || profile.getBirthday() == null) {
            return false;
        }

        LocalDate today = LocalDate.now();
        LocalDate birthday = profile.getBirthday();
        return today.getMonthValue() == birthday.getMonthValue()
                && today.getDayOfMonth() == birthday.getDayOfMonth();
    }

    /**
     * 获取今日寿星列表（根据 UserProfile.birthday 字段判断）
     */
    public List<UserBirthday> getTodayBirthdays() {
        // 从 user_profile 表的 birthday 字段查询今日寿星
        List<UserProfile> profiles = userProfileMapper.getTodayBirthdays();

        List<UserBirthday> birthdays = new ArrayList<>();
        for (UserProfile profile : profiles) {
            UserBirthday birthday = new UserBirthday();
            birthday.setUserId(profile.getUserId());
            birthday.setAvatar(profile.getAvatar());
            birthday.setUsername(profile.getUsername());
            birthday.setNickname(profile.getNickname());
            birthday.setRealName(profile.getRealName());

            if (profile.getBirthday() != null) {
                birthday.setBirthdayMonth(profile.getBirthday().getMonthValue());
                birthday.setBirthdayDay(profile.getBirthday().getDayOfMonth());
            }

            birthdays.add(birthday);
        }

        return birthdays;
    }

    /**
     * 获取用户的祝福列表
     */
    public List<BirthdayWish> getUserWishes(Long userId, Integer year) {
        LambdaQueryWrapper<BirthdayWish> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(BirthdayWish::getUserId, userId);
        if (year != null) {
            wrapper.eq(BirthdayWish::getWishYear, year);
        }
        wrapper.orderByDesc(BirthdayWish::getCreatedAt);

        List<BirthdayWish> wishes = list(wrapper);

        // 填充发送者信息
        wishes.forEach(wish -> {
            if (wish.getSenderId() != null) {
                User sender = userService.getById(wish.getSenderId());
                if (sender != null) {
                    wish.setSenderName(sender.getRealName() != null ? sender.getRealName() : sender.getUsername());

                    // 从UserProfile获取头像
                    LambdaQueryWrapper<UserProfile> profileWrapper = new LambdaQueryWrapper<>();
                    profileWrapper.eq(UserProfile::getUserId, sender.getId());
                    UserProfile profile = userProfileService.getOne(profileWrapper);
                    if (profile != null) {
                        wish.setSenderAvatar(profile.getAvatar());
                    }
                }
            }
        });

        return wishes;
    }

    /**
     * 发送祝福
     */
    @Transactional
    public BirthdayWish sendWish(Long userId, Long senderId, String content) {
        BirthdayWish wish = new BirthdayWish();
        wish.setUserId(userId);
        wish.setSenderId(senderId);
        wish.setContent(content);
        wish.setWishYear(LocalDate.now().getYear());
        wish.setCreatedAt(LocalDateTime.now());

        save(wish);
        return wish;
    }
}
