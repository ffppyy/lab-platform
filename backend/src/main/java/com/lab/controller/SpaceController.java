package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.MentorGroup;
import com.lab.entity.UserProfile;
import com.lab.entity.UserQuote;
import com.lab.entity.UserTimeline;
import com.lab.service.MentorGroupService;
import com.lab.service.UserProfileService;
import com.lab.service.UserQuoteService;
import com.lab.service.UserTimelineService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 星际空间控制器
 *
 * @author lab
 */
@Api(tags = "星际空间", description = "星际导师制个人空间")
@RestController
@RequestMapping("/space")
@RequiredArgsConstructor
@CrossOrigin
public class SpaceController {

    private final MentorGroupService mentorGroupService;
    private final UserProfileService userProfileService;
    private final UserQuoteService userQuoteService;
    private final UserTimelineService userTimelineService;

    /**
     * 获取星系总览
     */
    @ApiOperation(value = "获取星系总览")
    @GetMapping("/galaxy")
    public Result<List<MentorGroup>> getGalaxy() {
        List<MentorGroup> groups = mentorGroupService.list();

        // 为每个组计算成员数量
        groups.forEach(group -> {
            List<UserProfile> members = mentorGroupService.getGroupMembers(group.getId());
            group.setStudentCount(members.size());
        });

        return Result.success(groups);
    }

    /**
     * 获取导师星球详情
     */
    @ApiOperation(value = "获取导师星球详情")
    @GetMapping("/planet/{groupId}")
    public Result<MentorGroup> getPlanet(@PathVariable Long groupId) {
        MentorGroup group = mentorGroupService.getById(groupId);
        return group != null ? Result.success(group) : Result.notFound("团队不存在");
    }

    /**
     * 获取团队成员列表
     */
    @ApiOperation(value = "获取团队成员列表")
    @GetMapping("/planet/{groupId}/members")
    public Result<List<UserProfile>> getGroupMembers(@PathVariable Long groupId) {
        List<UserProfile> members = mentorGroupService.getGroupMembers(groupId);
        return Result.success(members);
    }

    /**
     * 获取用户个人主页信息
     */
    @ApiOperation(value = "获取用户个人主页")
    @GetMapping("/user/{userId}")
    public Result<UserProfile> getUserProfile(@PathVariable Long userId) {
        UserProfile profile = userProfileService.getByUserId(userId);
        return profile != null ? Result.success(profile) : Result.notFound("用户不存在");
    }

    /**
     * 获取用户语录列表
     */
    @ApiOperation(value = "获取用户语录列表")
    @GetMapping("/user/{userId}/quotes")
    public Result<List<UserQuote>> getUserQuotes(
            @PathVariable Long userId,
            @ApiParam("是否包含隐藏内容") @RequestParam(defaultValue = "false") Boolean includeHidden) {
        List<UserQuote> quotes = userQuoteService.getUserQuotes(userId, includeHidden);
        return Result.success(quotes);
    }

    /**
     * 添加用户语录
     */
    @ApiOperation(value = "添加用户语录")
    @PostMapping("/user/{userId}/quotes")
    public Result<UserQuote> addUserQuote(
            @PathVariable Long userId,
            @RequestBody UserQuote userQuote) {
        // 设置所属用户
        userQuote.setUserId(userId);
        UserQuote created = userQuoteService.createUserQuote(userQuote);
        return Result.success("添加成功", created);
    }

    /**
     * 隐藏用户语录
     */
    @ApiOperation(value = "隐藏用户语录")
    @PutMapping("/user/{userId}/quotes/{quoteId}/hide")
    public Result<Void> hideUserQuote(
            @PathVariable Long userId,
            @PathVariable Long quoteId) {
        boolean success = userQuoteService.hideUserQuote(userId, quoteId);
        return success ? Result.success("隐藏成功", null) : Result.error("隐藏失败，语录不存在或无权限");
    }

    /**
     * 获取用户成长轨迹
     */
    @ApiOperation(value = "获取用户成长轨迹")
    @GetMapping("/user/{userId}/timeline")
    public Result<List<UserTimeline>> getUserTimeline(@PathVariable Long userId) {
        List<UserTimeline> timeline = userTimelineService.getUserTimeline(userId);
        return Result.success(timeline);
    }

    /**
     * 添加用户成长轨迹
     */
    @ApiOperation(value = "添加用户成长轨迹")
    @PostMapping("/user/{userId}/timeline")
    public Result<UserTimeline> addUserTimeline(
            @PathVariable Long userId,
            @RequestBody UserTimeline timeline) {
        timeline.setUserId(userId);
        UserTimeline created = userTimelineService.createUserTimeline(timeline);
        return Result.success("添加成功", created);
    }

    /**
     * 更新用户成长轨迹
     */
    @ApiOperation(value = "更新用户成长轨迹")
    @PutMapping("/user/{userId}/timeline/{timelineId}")
    public Result<Void> updateUserTimeline(
            @PathVariable Long userId,
            @PathVariable Long timelineId,
            @RequestBody UserTimeline timeline) {
        timeline.setId(timelineId);
        timeline.setUserId(userId);
        boolean success = userTimelineService.updateById(timeline);
        return success ? Result.success("更新成功", null) : Result.error("更新失败");
    }

    /**
     * 删除用户成长轨迹
     */
    @ApiOperation(value = "删除用户成长轨迹")
    @DeleteMapping("/user/{userId}/timeline/{timelineId}")
    public Result<Void> deleteUserTimeline(
            @PathVariable Long userId,
            @PathVariable Long timelineId) {
        boolean success = userTimelineService.deleteUserTimeline(userId, timelineId);
        return success ? Result.success("删除成功", null) : Result.error("删除失败，无权限");
    }
}
