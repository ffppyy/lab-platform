package com.lab.ai.service;

import com.lab.ai.dto.UserModelConfigDTO;
import com.lab.entity.UserModelConfig;

import java.util.List;

/**
 * 用户AI模型配置服务
 */
public interface UserModelConfigService {

    /**
     * 获取用户的模型配置
     */
    UserModelConfig getByUserId(Long userId);

    /**
     * 获取用户的模型配置DTO（隐藏API Key）
     */
    UserModelConfigDTO getConfigDTO(Long userId);

    /**
     * 保存或更新用户的模型配置
     */
    void saveOrUpdateConfig(Long userId, UserModelConfigDTO dto);

    /**
     * 删除用户的模型配置
     */
    void deleteConfig(Long userId);

    /**
     * 测试API连接
     */
    boolean testConnection(UserModelConfigDTO.TestConnectionRequest request);

    /**
     * 获取提供商选项列表
     */
    List<UserModelConfigDTO.ProviderOption> getProviderOptions();

    /**
     * 检查用户是否启用了自定义配置
     */
    boolean isUserConfigEnabled(Long userId);

    /**
     * 解密API Key
     */
    String decryptApiKey(String encryptedApiKey);

    /**
     * 加密API Key
     */
    String encryptApiKey(String plainApiKey);
}
