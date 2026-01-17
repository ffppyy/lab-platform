package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.Moment;
import com.lab.entity.MomentReaction;
import com.lab.service.ActivityScoreService;
import com.lab.service.MomentReactionService;
import com.lab.service.MomentService;
import com.lab.service.NotificationService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 动态表情反应控制器
 *
 * @author lab
 */
@Api(tags = "动态表情反应", description = "动态多表情点赞功能")
@RestController
@RequestMapping("/moment")
@RequiredArgsConstructor
@CrossOrigin
public class MomentReactionController {

    private final MomentReactionService momentReactionService;
    private final TokenService tokenService;
    private final ActivityScoreService activityScoreService;
    private final MomentService momentService;
    private final NotificationService notificationService;

    /**
     * 获取动态的表情反应统计
     */
    @ApiOperation(value = "获取动态的表情反应统计")
    @GetMapping("/{momentId}/reactions/stats")
    public Result<List<Map<String, Object>>> getReactionStats(
            @PathVariable Long momentId) {
        List<Map<String, Object>> stats = momentReactionService.getReactionStats(momentId);
        return Result.success(stats);
    }

    /**
     * 获取用户对动态的反应
     */
    @ApiOperation(value = "获取用户对动态的反应")
    @GetMapping("/{momentId}/reactions/my")
    public Result<MomentReaction> getMyReaction(
            @PathVariable Long momentId,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        MomentReaction reaction = momentReactionService.getUserReaction(momentId, userId);
        return Result.success(reaction);
    }

    /**
     * 切换反应（添加或移除）
     */
    @ApiOperation(value = "切换反应")
    @PostMapping("/{momentId}/reactions")
    public Result<String> toggleReaction(
            @PathVariable Long momentId,
            @RequestHeader("Authorization") String authorization,
            @ApiParam(value = "反应类型: like, love, fire, celebrate, surprised")
            @RequestParam String reactionType) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 检查是否是第一次点赞（用于通知）
        boolean isFirstReaction = momentReactionService.getUserReaction(momentId, userId) == null;

        boolean success = momentReactionService.toggleReaction(momentId, userId, reactionType);
        if (success) {
            // 点赞成功后，更新活跃度
            // 1. 更新点赞者的活跃度（+1分，发出点赞）
            activityScoreService.calculateAndUpdateActivityScore(userId);

            // 2. 更新动态作者的活跃度（+2分，收到点赞）
            Moment moment = momentService.getById(momentId);
            if (moment != null && moment.getUserId() != null) {
                activityScoreService.calculateAndUpdateActivityScore(moment.getUserId());

                // 3. 如果是第一次点赞，创建通知
                if (isFirstReaction && moment.getUserId() != 0L && !moment.getUserId().equals(userId)) {
                    String sourceContent = moment.getContent();
                    if (sourceContent != null && sourceContent.length() > 50) {
                        sourceContent = sourceContent.substring(0, 50) + "...";
                    }
                    notificationService.createLikeNotification(
                        moment.getUserId(),
                        userId,
                        "moment",
                        momentId,
                        sourceContent
                    );
                }
            }

            return Result.success("操作成功");
        }
        return Result.error("操作失败");
    }

    /**
     * 移除反应
     */
    @ApiOperation(value = "移除反应")
    @DeleteMapping("/{momentId}/reactions")
    public Result<String> removeReaction(
            @PathVariable Long momentId,
            @RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        boolean success = momentReactionService.removeReaction(momentId, userId);
        if (success) {
            // 取消点赞后，更新活跃度
            // 1. 更新取消点赞者的活跃度
            activityScoreService.calculateAndUpdateActivityScore(userId);

            // 2. 更新动态作者的活跃度
            Moment moment = momentService.getById(momentId);
            if (moment != null && moment.getUserId() != null) {
                activityScoreService.calculateAndUpdateActivityScore(moment.getUserId());
            }

            return Result.success("移除成功");
        }
        return Result.error("移除失败");
    }

    /**
     * 获取动态的所有反应
     */
    @ApiOperation(value = "获取动态的所有反应")
    @GetMapping("/{momentId}/reactions")
    public Result<List<MomentReaction>> getMomentReactions(
            @PathVariable Long momentId) {
        List<MomentReaction> reactions = momentReactionService.getMomentReactions(momentId);
        return Result.success(reactions);
    }
}
