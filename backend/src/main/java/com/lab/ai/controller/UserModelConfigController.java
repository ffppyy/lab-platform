package com.lab.ai.controller;

import com.lab.ai.dto.UserModelConfigDTO;
import com.lab.ai.service.UserModelConfigService;
import com.lab.common.Result;
import com.lab.service.TokenService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 用户AI模型配置控制器
 */
@Slf4j
@Api(tags = "用户AI模型配置")
@RestController
@RequestMapping("/ai/user/config")
@RequiredArgsConstructor
@CrossOrigin
public class UserModelConfigController {

    private final UserModelConfigService configService;
    private final TokenService tokenService;

    /**
     * 从请求中获取用户ID
     */
    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        return tokenService.getUserIdFromToken(token);
    }

    /**
     * 获取提供商选项列表
     */
    @ApiOperation("获取提供商选项")
    @GetMapping("/providers")
    public Result<List<UserModelConfigDTO.ProviderOption>> getProviders() {
        List<UserModelConfigDTO.ProviderOption> providers = configService.getProviderOptions();
        return Result.success(providers);
    }

    /**
     * 获取用户的模型配置
     */
    @ApiOperation("获取用户模型配置")
    @GetMapping
    public Result<UserModelConfigDTO> getConfig(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        UserModelConfigDTO config = configService.getConfigDTO(userId);
        return Result.success(config);
    }

    /**
     * 保存或更新用户的模型配置
     */
    @ApiOperation("保存用户模型配置")
    @PostMapping
    public Result<Void> saveConfig(
            @RequestBody UserModelConfigDTO dto,
            HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        // 验证提供商
        List<UserModelConfigDTO.ProviderOption> providers = configService.getProviderOptions();
        boolean validProvider = providers.stream()
                .anyMatch(p -> p.getValue().equals(dto.getProvider()));
        if (!validProvider) {
            return Result.error("不支持的提供商");
        }

        // 验证必要字段
        if (dto.getApiKey() == null || dto.getApiKey().trim().isEmpty()) {
            return Result.error("API Key 不能为空");
        }

        configService.saveOrUpdateConfig(userId, dto);
        return Result.success();
    }

    /**
     * 删除用户的模型配置
     */
    @ApiOperation("删除用户模型配置")
    @DeleteMapping
    public Result<Void> deleteConfig(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        configService.deleteConfig(userId);
        return Result.success();
    }

    /**
     * 测试API连接
     */
    @ApiOperation("测试API连接")
    @PostMapping("/test")
    public Result<Boolean> testConnection(@RequestBody UserModelConfigDTO.TestConnectionRequest testRequest) {
        boolean success = configService.testConnection(testRequest);
        return Result.success(success);
    }

    /**
     * 切换启用/禁用用户配置
     */
    @ApiOperation("切换用户配置启用状态")
    @PostMapping("/toggle")
    public Result<Void> toggleConfig(
            @RequestParam Integer enabled,
            HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) {
            return Result.error("请先登录");
        }

        UserModelConfigDTO dto = new UserModelConfigDTO();
        dto.setEnabled(enabled);

        configService.saveOrUpdateConfig(userId, dto);
        return Result.success();
    }
}
