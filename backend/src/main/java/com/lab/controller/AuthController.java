package com.lab.controller;

import com.lab.common.Result;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.service.TokenService;
import com.lab.service.UserService;
import com.lab.service.UserProfileService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器
 *
 * @author lab
 */
@Api(tags = "认证")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
@CrossOrigin
public class AuthController {

    private final UserService userService;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileService userProfileService;

    @Value("${lab.register.invite-code}")
    private String inviteCode;

    @Value("${lab.register.enabled:true}")
    private Boolean registerEnabled;

    /**
     * 用户注册
     */
    @ApiOperation("用户注册")
    @PostMapping("/register")
    public Result<Map<String, Object>> register(
            @RequestBody User user,
            @ApiParam("注册口令") @RequestParam("inviteCode") String inputInviteCode) {

        // 检查注册是否开启
        if (!registerEnabled) {
            return Result.error("注册功能已关闭");
        }

        // 验证注册口令
        if (inputInviteCode == null || !inputInviteCode.equals(inviteCode)) {
            return Result.error("注册口令错误，请联系实验室管理员获取正确的口令");
        }

        // 检查用户名是否已存在
        if (userService.getByUsername(user.getUsername()) != null) {
            return Result.error("用户名已存在");
        }

        // 检查昵称是否已存在
        if (user.getNickname() != null && !user.getNickname().trim().isEmpty()) {
            User existingUser = userService.lambdaQuery()
                    .eq(User::getNickname, user.getNickname().trim())
                    .one();
            if (existingUser != null) {
                return Result.error("该昵称已被使用，请更换一个");
            }
            user.setNickname(user.getNickname().trim());
        }

        // 创建用户
        boolean success = userService.createUser(user);
        if (!success) {
            return Result.error("注册失败");
        }

        // 生成token
        User createdUser = userService.getByUsername(user.getUsername());
        String token = tokenService.generateToken(createdUser);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", createdUser);

        return Result.success("注册成功", data);
    }

    /**
     * 用户登录
     */
    @ApiOperation("用户登录")
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody User user, javax.servlet.http.HttpServletRequest request) {
        User existUser = userService.getByUsername(user.getUsername());
        if (existUser == null) {
            return Result.error("用户不存在");
        }

        // 验证密码
        if (!passwordEncoder.matches(user.getPassword(), existUser.getPassword())) {
            return Result.error("密码错误");
        }

        // 检查用户状态
        if (existUser.getStatus() == 0) {
            return Result.error("账号已被禁用");
        }

        // 更新最后登录时间和IP
        existUser.setLastLoginTime(java.time.LocalDateTime.now());
        existUser.setLastLoginIp(getClientIp(request));
        userService.updateById(existUser);

        // 生成token
        String token = tokenService.generateToken(existUser);

        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("user", existUser);

        return Result.success("登录成功", data);
    }

    /**
     * 获取客户端IP地址
     */
    private String getClientIp(javax.servlet.http.HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_CLIENT_IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("HTTP_X_FORWARDED_FOR");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        // 如果是多个IP，取第一个
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    /**
     * 获取当前用户信息
     */
    @ApiOperation("获取当前用户信息")
    @GetMapping("/user-info")
    public Result<Map<String, Object>> getUserInfo(@RequestHeader("Authorization") String authorization) {
        // 从token中解析用户信息
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        User userInfo = userService.getById(userId);
        if (userInfo == null) {
            return Result.error("用户不存在");
        }

        // 清除密码字段
        userInfo.setPassword(null);

        // 获取 UserProfile 中的头像信息
        UserProfile userProfile = userProfileService.getByUserId(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("id", userInfo.getId());
        data.put("username", userInfo.getUsername());
        data.put("email", userInfo.getEmail());
        data.put("phone", userInfo.getPhone());
        data.put("realName", userInfo.getRealName());
        data.put("nickname", userInfo.getNickname());
        data.put("status", userInfo.getStatus());
        data.put("role", userInfo.getRole());
        data.put("lastLoginTime", userInfo.getLastLoginTime());
        data.put("lastLoginIp", userInfo.getLastLoginIp());
        data.put("createdAt", userInfo.getCreatedAt());

        // 添加 UserProfile 相关字段
        if (userProfile != null) {
            data.put("avatar", userProfile.getAvatar());
            data.put("groupId", userProfile.getGroupId());
            data.put("bio", userProfile.getBio());
            data.put("motto", userProfile.getMotto());
            data.put("researchDirection", userProfile.getResearchDirection());
            data.put("birthday", userProfile.getBirthday());
        }

        return Result.success(data);
    }

    /**
     * 更新当前用户信息
     */
    @ApiOperation("更新当前用户信息")
    @PutMapping("/user-info")
    public Result<Void> updateUserInfo(@RequestHeader("Authorization") String authorization, @RequestBody Map<String, Object> params) {
        // 从token中解析用户信息
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        User existUser = userService.getById(userId);
        if (existUser == null) {
            return Result.error("用户不存在");
        }

        // 更新允许修改的字段
        if (params.containsKey("email")) {
            existUser.setEmail((String) params.get("email"));
        }
        if (params.containsKey("phone")) {
            existUser.setPhone((String) params.get("phone"));
        }
        if (params.containsKey("realName")) {
            existUser.setRealName((String) params.get("realName"));
        }
        if (params.containsKey("nickname")) {
            String newNickname = ((String) params.get("nickname")).trim();
            // 检查昵称是否已被其他用户使用
            User existingUser = userService.lambdaQuery()
                    .eq(User::getNickname, newNickname)
                    .ne(User::getId, userId)  // 排除当前用户
                    .one();
            if (existingUser != null) {
                return Result.error("该昵称已被使用，请更换一个");
            }
            existUser.setNickname(newNickname);
        }

        boolean success = userService.updateById(existUser);
        if (!success) {
            return Result.error("更新失败");
        }

        // 更新 UserProfile 表中的字段（avatar, groupId, bio, motto, researchDirection等）
        UserProfile userProfile = userProfileService.getByUserId(userId);
        boolean needsUpdate = false;

        // 检查是否需要更新UserProfile相关字段
        if (params.containsKey("avatar") || params.containsKey("groupId") ||
            params.containsKey("bio") || params.containsKey("motto") ||
            params.containsKey("researchDirection") || params.containsKey("skills") ||
            params.containsKey("grade") || params.containsKey("entryDate") ||
            params.containsKey("graduationDate") || params.containsKey("birthday")) {

            if (userProfile == null) {
                // 如果 userProfile 不存在，创建一个
                userProfile = new UserProfile();
                userProfile.setUserId(userId);
            }

            if (params.containsKey("avatar")) {
                userProfile.setAvatar((String) params.get("avatar"));
                needsUpdate = true;
            }
            if (params.containsKey("groupId")) {
                Object groupIdObj = params.get("groupId");
                if (groupIdObj != null) {
                    userProfile.setGroupId(((Number) groupIdObj).longValue());
                    needsUpdate = true;
                }
            }
            if (params.containsKey("bio")) {
                userProfile.setBio((String) params.get("bio"));
                needsUpdate = true;
            }
            if (params.containsKey("motto")) {
                userProfile.setMotto((String) params.get("motto"));
                needsUpdate = true;
            }
            if (params.containsKey("researchDirection")) {
                userProfile.setResearchDirection((String) params.get("researchDirection"));
                needsUpdate = true;
            }
            if (params.containsKey("skills")) {
                userProfile.setSkills((String) params.get("skills"));
                needsUpdate = true;
            }
            if (params.containsKey("grade")) {
                userProfile.setGrade((String) params.get("grade"));
                needsUpdate = true;
            }
            if (params.containsKey("entryDate")) {
                Object entryDateObj = params.get("entryDate");
                if (entryDateObj != null && !entryDateObj.equals("")) {
                    userProfile.setEntryDate(java.time.LocalDate.parse(entryDateObj.toString()));
                    needsUpdate = true;
                }
            }
            if (params.containsKey("graduationDate")) {
                Object graduationDateObj = params.get("graduationDate");
                if (graduationDateObj != null && !graduationDateObj.equals("")) {
                    userProfile.setGraduationDate(java.time.LocalDate.parse(graduationDateObj.toString()));
                    needsUpdate = true;
                }
            }
            if (params.containsKey("birthday")) {
                Object birthdayObj = params.get("birthday");
                if (birthdayObj != null && !birthdayObj.equals("")) {
                    userProfile.setBirthday(java.time.LocalDate.parse(birthdayObj.toString()));
                } else {
                    userProfile.setBirthday(null);
                }
                needsUpdate = true;
            }

            if (needsUpdate) {
                if (userProfile.getId() != null) {
                    userProfileService.updateById(userProfile);
                } else {
                    userProfileService.save(userProfile);
                }
            }
        }

        return Result.success("更新成功", null);
    }

    /**
     * 更新用户头像
     */
    @ApiOperation("更新用户头像")
    @PostMapping("/avatar")
    public Result<Map<String, String>> updateAvatar(
            @RequestHeader("Authorization") String authorization,
            @RequestParam("file") MultipartFile file) {
        // 从token中解析用户信息
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        // 验证文件
        if (file.isEmpty()) {
            return Result.error("请选择文件");
        }

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || (!contentType.startsWith("image/"))) {
            return Result.error("只支持图片文件");
        }

        // 验证文件大小（5MB）
        if (file.getSize() > 5 * 1024 * 1024) {
            return Result.error("头像大小不能超过5MB");
        }

        try {
            // 创建头像上传目录
            String uploadPath = "./uploads/images/avatars/";
            String relativePath = "images/avatars/";
            String fullPath = uploadPath;

            java.io.File dir = new java.io.File(fullPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 生成文件名
            String originalFilename = file.getOriginalFilename();
            String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String filename = userId + "_" + System.currentTimeMillis() + extension;

            // 保存文件
            Path filePath = Paths.get(fullPath + filename);
            Files.copy(file.getInputStream(), filePath);

            // 更新用户资料中的头像
            // 注意：这里需要同时更新 User 表和 UserProfile 表
            // 简化起见，这里只返回URL，前端需要再调用更新接口

            // 构建相对路径URL（/api/file 是 context-path + 资源映射路径）
            String fileUrl = "/api/file/" + relativePath + filename;

            Map<String, String> data = new HashMap<>();
            data.put("url", fileUrl);
            data.put("filename", filename);

            return Result.success("上传成功", data);
        } catch (Exception e) {
            return Result.error("头像上传失败: " + e.getMessage());
        }
    }

    /**
     * 修改密码
     */
    @ApiOperation("修改密码")
    @PostMapping("/change-password")
    public Result<Void> changePassword(@RequestHeader("Authorization") String authorization, @RequestBody Map<String, String> params) {
        // 从token中解析用户信息
        String token = authorization.replace("Bearer ", "");
        Long userId = tokenService.getUserIdFromToken(token);

        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        String oldPassword = params.get("oldPassword");
        String newPassword = params.get("newPassword");

        // 验证旧密码
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            return Result.error("原密码错误");
        }

        // 更新密码
        user.setPassword(passwordEncoder.encode(newPassword));
        boolean success = userService.updateById(user);

        if (!success) {
            return Result.error("修改密码失败");
        }

        return Result.success("修改密码成功", null);
    }

    /**
     * 用户登出
     */
    @ApiOperation("用户登出")
    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.success("登出成功", null);
    }
}
