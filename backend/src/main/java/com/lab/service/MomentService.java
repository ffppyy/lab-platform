package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Favorite;
import com.lab.entity.Moment;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.mapper.MomentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 动态服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class MomentService extends ServiceImpl<MomentMapper, Moment> {

    private final UserService userService;
    private final UserProfileService userProfileService;
    private final FavoriteService favoriteService;

    /**
     * 获取时间线
     */
    public IPage<Moment> getTimeline(String keyword, Integer pageNum, Integer pageSize) {
        Page<Moment> page = new Page<>(pageNum, pageSize);

        // 构建查询条件
        LambdaQueryWrapper<Moment> queryWrapper = new LambdaQueryWrapper<Moment>()
                .orderByDesc(Moment::getIsPinned)
                .orderByDesc(Moment::getCreatedAt);

        // 如果有关键词，添加搜索条件
        if (keyword != null && !keyword.trim().isEmpty()) {
            queryWrapper.like(Moment::getContent, keyword.trim());
        }

        IPage<Moment> result = page(page, queryWrapper);

        // 填充用户信息
        enrichMomentsUserInfo(result.getRecords());
        return result;
    }

    /**
     * 获取用户动态
     */
    public IPage<Moment> getUserMoments(Long userId, Integer pageNum, Integer pageSize) {
        Page<Moment> page = new Page<>(pageNum, pageSize);
        IPage<Moment> result = lambdaQuery()
                .eq(Moment::getUserId, userId)
                .orderByDesc(Moment::getCreatedAt)
                .page(page);

        // 填充用户信息
        enrichMomentsUserInfo(result.getRecords());
        return result;
    }

    /**
     * 获取话题动态
     */
    public IPage<Moment> getTopicMoments(String topic, Integer pageNum, Integer pageSize) {
        Page<Moment> page = new Page<>(pageNum, pageSize);
        IPage<Moment> result = lambdaQuery()
                .eq(Moment::getTopic, topic)
                .orderByDesc(Moment::getCreatedAt)
                .page(page);

        // 填充用户信息
        enrichMomentsUserInfo(result.getRecords());
        return result;
    }

    /**
     * 批量填充动态的用户信息
     */
    private void enrichMomentsUserInfo(List<Moment> moments) {
        if (moments == null || moments.isEmpty()) {
            return;
        }

        // 获取所有用户ID（排除匿名的动态）
        Set<Long> userIds = moments.stream()
                .filter(m -> m.getIsAnonymous() == null || m.getIsAnonymous() != 1) // 不是匿名的才查询
                .map(Moment::getUserId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 批量查询用户信息
        final Map<Long, User> userMap;
        final Map<Long, UserProfile> profileMap;

        if (!userIds.isEmpty()) {
            List<User> users = userService.listByIds(userIds);
            userMap = users.stream()
                    .collect(Collectors.toMap(User::getId, u -> u));

            // 批量查询用户资料信息
            List<UserProfile> profiles = userProfileService.list(
                    userProfileService.lambdaQuery()
                            .in(UserProfile::getUserId, userIds)
                            .getWrapper()
            );
            profileMap = profiles.stream()
                    .collect(Collectors.toMap(UserProfile::getUserId, p -> p));
        } else {
            userMap = new java.util.HashMap<>();
            profileMap = new java.util.HashMap<>();
        }

        // 填充信息
        moments.forEach(moment -> {
            // 处理匿名动态
            if (moment.getIsAnonymous() != null && moment.getIsAnonymous() == 1) {
                moment.setUsername("匿名用户");
                moment.setRealName("匿名用户");
                moment.setAvatar(null);
            } else {
                // 填充发布者信息
                if (moment.getUserId() != null) {
                    User user = userMap.get(moment.getUserId());
                    if (user != null) {
                        moment.setUsername(user.getUsername());
                        moment.setNickname(user.getNickname());
                        moment.setRealName(user.getRealName());
                    }

                    UserProfile profile = profileMap.get(moment.getUserId());
                    if (profile != null) {
                        moment.setAvatar(profile.getAvatar());
                    }
                }
            }
        });
    }

    /**
     * 获取用户的收藏列表（包含动态详情）
     */
    public IPage<Moment> getUserFavorites(Long userId, Integer pageNum, Integer pageSize) {
        // 获取用户的收藏列表
        List<Favorite> favorites = favoriteService.getUserFavorites(userId);

        if (favorites.isEmpty()) {
            // 返回空分页结果
            Page<Moment> emptyPage = new Page<>(pageNum, pageSize);
            emptyPage.setRecords(new java.util.ArrayList<>());
            emptyPage.setTotal(0);
            return emptyPage;
        }

        // 提取momentId列表
        List<Long> momentIds = favorites.stream()
                .map(Favorite::getMomentId)
                .collect(Collectors.toList());

        // 分页查询（注意：这里需要手动分页，因为momentIds是全量的）
        int fromIndex = (pageNum - 1) * pageSize;
        int toIndex = Math.min(fromIndex + pageSize, momentIds.size());

        if (fromIndex >= momentIds.size()) {
            // 超出范围
            Page<Moment> emptyPage = new Page<>(pageNum, pageSize);
            emptyPage.setRecords(new java.util.ArrayList<>());
            emptyPage.setTotal(0);
            return emptyPage;
        }

        List<Long> pagedMomentIds = momentIds.subList(fromIndex, toIndex);

        // 查询动态详情
        List<Moment> moments = listByIds(pagedMomentIds);

        // 按收藏时间倒序排序
        Map<Long, Favorite> favoriteMap = favorites.stream()
                .collect(Collectors.toMap(Favorite::getMomentId, f -> f));
        moments.sort((a, b) -> {
            Favorite favA = favoriteMap.get(a.getId());
            Favorite favB = favoriteMap.get(b.getId());

            // 处理可能的null值
            if (favA == null || favA.getCreatedAt() == null) return 1;
            if (favB == null || favB.getCreatedAt() == null) return -1;

            return favB.getCreatedAt().compareTo(favA.getCreatedAt());
        });

        // 填充用户信息
        enrichMomentsUserInfo(moments);

        // 构造分页结果
        Page<Moment> page = new Page<>(pageNum, pageSize);
        page.setRecords(moments);
        page.setTotal(momentIds.size());
        return page;
    }
}
