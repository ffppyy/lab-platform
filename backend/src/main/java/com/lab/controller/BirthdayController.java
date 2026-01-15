package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.BirthdayWish;
import com.lab.entity.UserBirthday;
import com.lab.service.BirthdayService;
import com.lab.service.TokenService;
import com.lab.service.UserService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 生日祝福控制器
 *
 * @author lab
 */
@Api(tags = "生日祝福", description = "生日提醒和祝福功能")
@RestController
@RequestMapping("/birthday")
@RequiredArgsConstructor
@CrossOrigin
public class BirthdayController {

    private final BirthdayService birthdayService;
    private final TokenService tokenService;
    private final UserService userService;

    /**
     * 获取今日寿星列表
     */
    @ApiOperation(value = "获取今日寿星列表")
    @GetMapping("/today")
    public Result<List<UserBirthday>> getTodayBirthdays() {
        List<UserBirthday> birthdays = birthdayService.getTodayBirthdays();
        return Result.success(birthdays);
    }

    /**
     * 获取我的生日设置
     */
    @ApiOperation(value = "获取我的生日设置")
    @GetMapping("/my")
    public Result<UserBirthday> getMyBirthday(@RequestHeader("Authorization") String authorization) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        UserBirthday birthday = birthdayService.getUserBirthday(userId);
        return Result.success(birthday);
    }

    /**
     * 更新我的生日设置
     */
    @ApiOperation(value = "更新我的生日设置")
    @PutMapping("/my")
    public Result<String> updateMyBirthday(
            @RequestHeader("Authorization") String authorization,
            @RequestBody UserBirthday userBirthday) {
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        userBirthday.setUserId(userId);
        boolean success = birthdayService.saveOrUpdateBirthday(userBirthday);
        return success ? Result.success("保存成功") : Result.error("保存失败");
    }

    /**
     * 获取用户的祝福列表
     */
    @ApiOperation(value = "获取用户的祝福列表")
    @GetMapping("/user/{userId}/wishes")
    public Result<List<BirthdayWish>> getUserWishes(
            @PathVariable Long userId,
            @RequestParam(required = false) Integer year) {
        List<BirthdayWish> wishes = birthdayService.getUserWishes(userId, year);
        return Result.success(wishes);
    }

    /**
     * 发送祝福
     */
    @ApiOperation(value = "发送祝福")
    @PostMapping("/user/{userId}/wishes")
    public Result<BirthdayWish> sendWish(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long userId,
            @RequestBody BirthdayWish wish) {
        String token = authorization.replace("Bearer ", "");
        Long senderId = tokenService.getUserIdFromToken(token);

        // 如果发送者希望匿名，将senderId设为null
        Boolean isAnonymous = wish.getSenderId() == null;
        if (isAnonymous) {
            senderId = null;
        }

        BirthdayWish savedWish = birthdayService.sendWish(userId, senderId, wish.getContent());
        return Result.success("祝福发送成功", savedWish);
    }
}
