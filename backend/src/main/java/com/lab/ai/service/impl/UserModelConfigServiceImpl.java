package com.lab.ai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.ai.dto.UserModelConfigDTO;
import com.lab.ai.service.UserModelConfigService;
import com.lab.entity.UserModelConfig;
import com.lab.mapper.UserModelConfigMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * 用户AI模型配置服务实现
 */
@Slf4j
@Service
public class UserModelConfigServiceImpl extends ServiceImpl<UserModelConfigMapper, UserModelConfig>
        implements UserModelConfigService {

    @Value("${ai.encryption.key:lab-platform-2024-ai-key}")
    private String encryptionKey;

    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/ECB/PKCS5Padding";

    @Override
    public UserModelConfig getByUserId(Long userId) {
        LambdaQueryWrapper<UserModelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserModelConfig::getUserId, userId);
        return getOne(wrapper);
    }

    @Override
    public UserModelConfigDTO getConfigDTO(Long userId) {
        UserModelConfig config = getByUserId(userId);
        if (config == null) {
            return null;
        }

        UserModelConfigDTO dto = new UserModelConfigDTO();
        dto.setProvider(config.getProvider());
        dto.setBaseUrl(config.getBaseUrl());
        dto.setModelName(config.getModelName());
        dto.setTemperature(config.getTemperature());
        dto.setMaxTokens(config.getMaxTokens());
        dto.setEnabled(config.getEnabled());
        // 不返回 API Key
        dto.setApiKey(null);

        return dto;
    }

    @Override
    @Transactional
    public void saveOrUpdateConfig(Long userId, UserModelConfigDTO dto) {
        UserModelConfig config = getByUserId(userId);

        if (config == null) {
            config = new UserModelConfig();
            config.setUserId(userId);
        }

        config.setProvider(dto.getProvider());
        config.setBaseUrl(dto.getBaseUrl());
        config.setModelName(dto.getModelName());
        config.setTemperature(dto.getTemperature());
        config.setMaxTokens(dto.getMaxTokens());
        config.setEnabled(dto.getEnabled() != null ? dto.getEnabled() : 1);

        // 加密 API Key
        if (dto.getApiKey() != null && !dto.getApiKey().isEmpty()) {
            config.setApiKey(encryptApiKey(dto.getApiKey()));
        } else if (config.getApiKey() == null) {
            // 如果没有提供新 key 且旧 key 也为空，设置默认值
            config.setApiKey("");
        }

        saveOrUpdate(config);
        log.info("用户 {} 更新了AI模型配置: provider={}, model={}", userId, dto.getProvider(), dto.getModelName());
    }

    @Override
    @Transactional
    public void deleteConfig(Long userId) {
        LambdaQueryWrapper<UserModelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserModelConfig::getUserId, userId);
        remove(wrapper);
        log.info("用户 {} 删除了AI模型配置", userId);
    }

    @Override
    public boolean testConnection(UserModelConfigDTO.TestConnectionRequest request) {
        try {
            String baseUrl = getBaseUrl(request.getProvider(), request.getBaseUrl());

            ChatLanguageModel model = OpenAiChatModel.builder()
                    .baseUrl(baseUrl)
                    .apiKey(request.getApiKey())
                    .modelName(request.getModelName())
                    .timeout(Duration.ofSeconds(30))
                    .maxTokens(100)
                    .build();

            // 发送简单测试请求
            String response = model.generate("Hi,WHO ARE YOU");
            boolean success = response != null && !response.isEmpty();

            log.info("测试LLM连接: provider={}, model={}, success={}",
                    request.getProvider(), request.getModelName(), success);

            return success;
        } catch (Exception e) {
            log.error("测试LLM连接失败: provider={}, model={}",
                    request.getProvider(), request.getModelName(), e);
            return false;
        }
    }

    @Override
    public List<UserModelConfigDTO.ProviderOption> getProviderOptions() {
        List<UserModelConfigDTO.ProviderOption> options = new ArrayList<>();

        // 智谱AI
        options.add(new UserModelConfigDTO.ProviderOption(
                "zhipu",
                "智谱AI",
                "glm-4.5-air",
                "https://open.bigmodel.cn/api/paas/v4"
        ));

        // 通义千问
        options.add(new UserModelConfigDTO.ProviderOption(
                "qianfan",
                "通义千问",
                "qwen-plus",
                "https://dashscope.aliyuncs.com/compatible-mode/v1"
        ));

        // DeepSeek
        options.add(new UserModelConfigDTO.ProviderOption(
                "deepseek",
                "DeepSeek",
                "deepseek-chat",
                "https://api.deepseek.com"
        ));

        // 豆包
        options.add(new UserModelConfigDTO.ProviderOption(
                "doubao",
                "豆包",
                "doubao-pro-32k",
                "https://ark.cn-beijing.volces.com/api/v3"
        ));

        return options;
    }

    @Override
    public boolean isUserConfigEnabled(Long userId) {
        UserModelConfig config = getByUserId(userId);
        return config != null && config.getEnabled() != null && config.getEnabled() == 1;
    }

    @Override
    public String decryptApiKey(String encryptedApiKey) {
        if (encryptedApiKey == null || encryptedApiKey.isEmpty()) {
            return "";
        }

        try {
            // 确保密钥长度为16字节
            byte[] keyBytes = adjustKeyLength(encryptionKey);

            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey);

            byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedApiKey));
            return new String(decryptedBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.error("解密API Key失败", e);
            return "";
        }
    }

    @Override
    public String encryptApiKey(String plainApiKey) {
        if (plainApiKey == null || plainApiKey.isEmpty()) {
            return "";
        }

        try {
            // 确保密钥长度为16字节
            byte[] keyBytes = adjustKeyLength(encryptionKey);

            SecretKeySpec secretKey = new SecretKeySpec(keyBytes, ALGORITHM);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey);

            byte[] encryptedBytes = cipher.doFinal(plainApiKey.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encryptedBytes);
        } catch (Exception e) {
            log.error("加密API Key失败", e);
            throw new RuntimeException("加密失败", e);
        }
    }

    /**
     * 调整密钥长度到16字节
     */
    private byte[] adjustKeyLength(String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
        byte[] adjustedKey = new byte[16];

        if (keyBytes.length >= 16) {
            System.arraycopy(keyBytes, 0, adjustedKey, 0, 16);
        } else {
            System.arraycopy(keyBytes, 0, adjustedKey, 0, keyBytes.length);
            // 填充剩余部分为0
            for (int i = keyBytes.length; i < 16; i++) {
                adjustedKey[i] = 0;
            }
        }

        return adjustedKey;
    }

    /**
     * 根据提供商获取基础URL
     */
    private String getBaseUrl(String provider, String customBaseUrl) {
        if (customBaseUrl != null && !customBaseUrl.isEmpty()) {
            return customBaseUrl;
        }

        return switch (provider) {
            case "zhipu" -> "https://open.bigmodel.cn/api/paas/v4";
            case "qianfan" -> "https://dashscope.aliyuncs.com/compatible-mode/v1";
            case "deepseek" -> "https://api.deepseek.com";
            case "doubao" -> "https://ark.cn-beijing.volces.com/api/v3";
            default -> "https://open.bigmodel.cn/api/paas/v4";
        };
    }
}
