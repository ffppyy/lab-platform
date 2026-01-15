package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.MomentReaction;
import com.lab.service.MomentReactionService;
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

        boolean success = momentReactionService.toggleReaction(momentId, userId, reactionType);
        return success ? Result.success("操作成功") : Result.error("操作失败");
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
        return success ? Result.success("移除成功") : Result.error("移除失败");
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
