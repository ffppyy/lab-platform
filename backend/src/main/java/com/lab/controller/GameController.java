package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.entity.Game;
import com.lab.service.GameService;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Api(tags = "游戏")
@RestController
@RequestMapping("/game")
@RequiredArgsConstructor
@CrossOrigin
public class GameController {

    private final GameService gameService;
    private final TokenService tokenService;

    @ApiOperation("获取游戏列表")
    @GetMapping("/list")
    public Result<PageResult<Game>> getList(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer ownedByLab,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "12") Integer pageSize) {

        IPage<Game> page = gameService.getGamePage(type, ownedByLab, keyword, pageNum, pageSize);
        Long userId = getUserId(authorization);
        if (userId != null) {
            for (Game g : page.getRecords()) {
                g.setIsWantPlay(gameService.isUserWantPlay(g.getId(), userId));
            }
        }
        return Result.success(PageResult.of(page.getCurrent(), page.getSize(), page.getTotal(), page.getRecords()));
    }

    @ApiOperation("获取游戏详情")
    @GetMapping("/{id}")
    public Result<Game> getDetail(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @PathVariable Long id) {

        Game game = gameService.getGameDetail(id);
        if (game == null) return Result.notFound("游戏不存在");

        Long userId = getUserId(authorization);
        if (userId != null) game.setIsWantPlay(gameService.isUserWantPlay(id, userId));
        return Result.success(game);
    }

    @ApiOperation("添加游戏")
    @PostMapping
    public Result<Game> add(@RequestHeader("Authorization") String authorization, @RequestBody Game game) {
        Long userId = getUserId(authorization);
        game.setCreatedBy(userId);
        if (game.getOwnedByLab() == null) game.setOwnedByLab(0);
        if (game.getWantPlayCount() == null) game.setWantPlayCount(0);
        if (game.getMinPlayers() == null) game.setMinPlayers(1);
        if (game.getDifficulty() == null) game.setDifficulty("medium");

        return gameService.save(game) ? Result.success("添加成功", game) : Result.error("添加失败");
    }

    @ApiOperation("AI生成游戏信息")
    @PostMapping("/generate-by-ai")
    public Result<Game> generateByAI(@RequestBody Map<String, String> params) {
        String name = params.get("name");
        String type = params.getOrDefault("type", "other");
        if (name == null || name.trim().isEmpty()) return Result.error("请输入游戏名称");
        return Result.success(gameService.generateGameInfoByAI(name.trim(), type));
    }

    @ApiOperation("更新游戏")
    @PutMapping("/{id}")
    public Result<Game> update(@PathVariable Long id, @RequestBody Game game) {
        if (gameService.getById(id) == null) return Result.notFound("游戏不存在");
        game.setId(id);
        return gameService.updateById(game) ? Result.success("更新成功", game) : Result.error("更新失败");
    }

    @ApiOperation("删除游戏")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        if (gameService.getById(id) == null) return Result.notFound("游戏不存在");
        return gameService.removeById(id) ? Result.success("删除成功") : Result.error("删除失败");
    }

    @ApiOperation("切换想玩")
    @PostMapping("/{id}/toggle-want")
    public Result<Map<String, Object>> toggleWant(@RequestHeader("Authorization") String authorization, @PathVariable Long id) {
        Long userId = getUserId(authorization);
        boolean isWant = gameService.toggleWantPlay(id, userId);
        Map<String, Object> data = new HashMap<>();
        data.put("isWantPlay", isWant);
        data.put("message", isWant ? "已添加到想玩" : "已取消想玩");
        return Result.success(data);
    }

    @ApiOperation("获取想玩用户")
    @GetMapping("/{id}/want-users")
    public Result<List<Map<String, Object>>> getWantUsers(@PathVariable Long id) {
        return Result.success(gameService.getWantPlayUsers(id));
    }

    private Long getUserId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return null;
        try {
            return tokenService.getUserIdFromToken(authorization.replace("Bearer ", ""));
        } catch (Exception e) {
            return null;
        }
    }
}
