package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.BirthdayWish;
import com.lab.entity.User;
import com.lab.entity.UserBirthday;
import com.lab.entity.UserProfile;
import com.lab.mapper.BirthdayWishMapper;
import com.lab.mapper.UserBirthdayMapper;
import com.lab.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 生日祝福服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class BirthdayService extends ServiceImpl<BirthdayWishMapper, BirthdayWish> {

    private final UserBirthdayMapper userBirthdayMapper;
    private final UserService userService;
    private final UserProfileService userProfileService;

    /**
     * 获取今日寿星列表
     */
    public List<UserBirthday> getTodayBirthdays() {
        List<UserBirthday> birthdays = userBirthdayMapper.getTodayBirthdays();
        // 填充用户信息
        birthdays.forEach(birthday -> {
            User user = userService.getById(birthday.getUserId());
            if (user != null) {
                birthday.setUsername(user.getUsername());
                birthday.setRealName(user.getRealName());

                // 从UserProfile获取头像
                LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
                wrapper.eq(UserProfile::getUserId, user.getId());
                UserProfile profile = userProfileService.getOne(wrapper);
                if (profile != null) {
                    birthday.setAvatar(profile.getAvatar());
                }
            }
        });
        return birthdays;
    }

    /**
     * 获取用户生日设置
     */
    public UserBirthday getUserBirthday(Long userId) {
        LambdaQueryWrapper<UserBirthday> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserBirthday::getUserId, userId);
        return userBirthdayMapper.selectOne(wrapper);
    }

    /**
     * 更新/创建用户生日设置
     */
    @Transactional
    public boolean saveOrUpdateBirthday(UserBirthday userBirthday) {
        LambdaQueryWrapper<UserBirthday> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserBirthday::getUserId, userBirthday.getUserId());
        UserBirthday existing = userBirthdayMapper.selectOne(wrapper);

        if (existing != null) {
            userBirthday.setId(existing.getId());
            return userBirthdayMapper.updateById(userBirthday) > 0;
        } else {
            return userBirthdayMapper.insert(userBirthday) > 0;
        }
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
        // 检查接收者是否允许接收祝福
        UserBirthday birthday = getUserBirthday(userId);
        if (birthday != null && birthday.getAcceptWishes() == 0) {
            throw new RuntimeException("该用户不接收生日祝福");
        }

        BirthdayWish wish = new BirthdayWish();
        wish.setUserId(userId);
        wish.setSenderId(senderId);
        wish.setContent(content);
        wish.setWishYear(LocalDate.now().getYear());
        wish.setCreatedAt(LocalDateTime.now());

        save(wish);
        return wish;
    }

    /**
     * 检查今天是否是某用户的生日
     */
    public boolean isTodayBirthday(Long userId) {
        LocalDate today = LocalDate.now();
        LambdaQueryWrapper<UserBirthday> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserBirthday::getUserId, userId);
        wrapper.eq(UserBirthday::getBirthdayMonth, today.getMonthValue());
        wrapper.eq(UserBirthday::getBirthdayDay, today.getDayOfMonth());
        return userBirthdayMapper.selectCount(wrapper) > 0;
    }
}
