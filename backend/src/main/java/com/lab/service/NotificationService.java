package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Notification;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 消息通知服务
 *
 * @author lab
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService extends ServiceImpl<NotificationMapper, Notification> {

    private final UserService userService;
    private final UserProfileService userProfileService;
    private final BirthdayService birthdayService;

    /**
     * 创建点赞通知
     */
    public void createLikeNotification(Long receiverId, Long senderId, String sourceType, Long sourceId, String sourceContent) {
        // 不给自己发送通知
        if (receiverId.equals(senderId)) {
            return;
        }

        User sender = userService.getById(senderId);
        if (sender == null) {
            return;
        }

        // 获取发送者头像
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserProfile::getUserId, senderId);
        UserProfile senderProfile = userProfileService.getOne(wrapper);
        String senderAvatar = senderProfile != null ? senderProfile.getAvatar() : null;
        String senderName = sender.getRealName() != null ? sender.getRealName() : sender.getUsername();

        Notification notification = new Notification();
        notification.setUserId(receiverId);
        notification.setType("like");
        notification.setContent(buildLikeContent(sourceType, senderName));
        notification.setSenderId(senderId);
        notification.setSenderName(senderName);
        notification.setSenderAvatar(senderAvatar);
        notification.setSourceType(sourceType);
        notification.setSourceId(sourceId);
        notification.setSourceContent(sourceContent);
        notification.setIsRead(false);
        notification.setCreatedAt(LocalDateTime.now());

        save(notification);
        log.info("创建点赞通知: 接收者={}, 发送者={}, 来源类型={}", receiverId, senderId, sourceType);
    }

    /**
     * 创建回复通知
     */
    public void createReplyNotification(Long receiverId, Long senderId, String sourceType, Long sourceId, String sourceContent) {
        // 不给自己发送通知
        if (receiverId.equals(senderId)) {
            return;
        }

        User sender = userService.getById(senderId);
        if (sender == null) {
            return;
        }

        // 获取发送者头像
        LambdaQueryWrapper<UserProfile> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserProfile::getUserId, senderId);
        UserProfile senderProfile = userProfileService.getOne(wrapper);
        String senderAvatar = senderProfile != null ? senderProfile.getAvatar() : null;
        String senderName = sender.getRealName() != null ? sender.getRealName() : sender.getUsername();

        Notification notification = new Notification();
        notification.setUserId(receiverId);
        notification.setType("reply");
        notification.setContent(buildReplyContent(sourceType, senderName));
        notification.setSenderId(senderId);
        notification.setSenderName(senderName);
        notification.setSenderAvatar(senderAvatar);
        notification.setSourceType(sourceType);
        notification.setSourceId(sourceId);
        notification.setSourceContent(sourceContent);
        notification.setIsRead(false);
        notification.setCreatedAt(LocalDateTime.now());

        save(notification);
        log.info("创建回复通知: 接收者={}, 发送者={}, 来源类型={}", receiverId, senderId, sourceType);
    }

    /**
     * 检查并发送生日提醒
     * 定时任务每天调用
     */
    public void checkAndSendBirthdayReminders() {
        // 获取所有用户
        List<User> allUsers = userService.list();

        for (User user : allUsers) {
            // 检查是否是今天生日
            if (birthdayService.isTodayBirthday(user.getId())) {
                // 给所有其他用户发送生日提醒
                sendBirthdayReminderToAll(user);
            }
        }
    }

    /**
     * 给所有用户发送生日提醒
     */
    private void sendBirthdayReminderToAll(User birthdayUser) {
        String birthdayUserName = birthdayUser.getRealName() != null ? birthdayUser.getRealName() : birthdayUser.getUsername();

        // 获取所有用户
        List<User> allUsers = userService.list();

        for (User user : allUsers) {
            // 不给自己发送提醒
            if (user.getId().equals(birthdayUser.getId())) {
                continue;
            }

            Notification notification = new Notification();
            notification.setUserId(user.getId());
            notification.setType("birthday");
            notification.setContent(String.format("今天是 %s 的生日，快去送祝福吧！", birthdayUserName));
            notification.setSenderId(null); // 系统消息
            notification.setSenderName("系统");
            notification.setSenderAvatar(null);
            notification.setSourceType("birthday");
            notification.setSourceId(birthdayUser.getId());
            notification.setSourceContent(birthdayUserName + "的生日");
            notification.setIsRead(false);
            notification.setCreatedAt(LocalDateTime.now());

            save(notification);
        }

        log.info("发送生日提醒: 生日用户={}", birthdayUserName);
    }

    /**
     * 获取用户的通知列表
     */
    public List<Notification> getUserNotifications(Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getCreatedAt);

        return list(wrapper);
    }

    /**
     * 获取用户的未读通知数量
     */
    public int getUnreadCount(Long userId) {
        return baseMapper.countUnread(userId);
    }

    /**
     * 标记通知为已读
     */
    public boolean markAsRead(Long notificationId, Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getId, notificationId)
                .eq(Notification::getUserId, userId);

        Notification notification = getOne(wrapper);
        if (notification != null) {
            notification.setIsRead(true);
            return updateById(notification);
        }
        return false;
    }

    /**
     * 标记所有通知为已读
     */
    public boolean markAllAsRead(Long userId) {
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, false);

        List<Notification> unreadNotifications = list(wrapper);
        for (Notification notification : unreadNotifications) {
            notification.setIsRead(true);
            updateById(notification);
        }

        return true;
    }

    /**
     * 构建点赞通知内容
     */
    private String buildLikeContent(String sourceType, String senderName) {
        switch (sourceType) {
            case "moment":
                return senderName + " 赞了你的动态";
            case "comment":
                return senderName + " 赞了你的评论";
            case "quote":
                return senderName + " 赞了你的名场面";
            case "document":
                return senderName + " 赞了你的文档";
            default:
                return senderName + " 赞了你的内容";
        }
    }

    /**
     * 构建回复通知内容
     */
    private String buildReplyContent(String sourceType, String senderName) {
        switch (sourceType) {
            case "moment":
                return senderName + " 回复了你的动态";
            case "comment":
                return senderName + " 回复了你的评论";
            case "quote":
                return senderName + " 回复了你的名场面";
            case "document":
                return senderName + " 评论了你的文档";
            default:
                return senderName + " 回复了你的内容";
        }
    }

    /**
     * 给所有用户发送更新日志通知
     */
    public void sendChangelogNotificationToAll(String version, String title, Long changelogId) {
        // 获取所有用户
        List<User> allUsers = userService.list();

        for (User user : allUsers) {
            Notification notification = new Notification();
            notification.setUserId(user.getId());
            notification.setType("changelog");
            notification.setContent(String.format("系统已更新至 %s：%s", version, title));
            notification.setSenderId(null); // 系统消息
            notification.setSenderName("系统更新");
            notification.setSenderAvatar(null);
            notification.setSourceType("changelog");
            notification.setSourceId(changelogId);
            notification.setSourceContent(version + " - " + title);
            notification.setIsRead(false);
            notification.setCreatedAt(LocalDateTime.now());

            save(notification);
        }

        log.info("发送更新日志通知: 版本={}, 标题={}, 通知用户数={}", version, title, allUsers.size());
    }
}
