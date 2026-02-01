package com.lab.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lab.common.Result;
import com.lab.config.LabProperties;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 站点配置控制器
 *
 * @author lab
 */
@Api(tags = "站点配置")
@RestController
@RequestMapping("/config")
@RequiredArgsConstructor
@CrossOrigin
public class ConfigController {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final LabProperties labProperties;

    /**
     * 获取配置文件路径
     */
    private String getConfigFile() {
        return labProperties.getConfigPath();
    }

    /**
     * 获取站点公开配置（游客模式、注册开关等）
     */
    @ApiOperation("获取站点公开配置")
    @GetMapping("/site")
    public Result<Map<String, Object>> getSiteConfig() {
        Map<String, Object> config = new HashMap<>();
        // 游客模式配置
        config.put("guestModeEnabled", labProperties.getGuest().isEnabled());
        // 注册开关配置
        config.put("registerEnabled", labProperties.getRegister().isEnabled());
        // 建站日期
        config.put("startDate", labProperties.getSite().getStartDate());
        return Result.success(config);
    }

    /**
     * 获取音乐配置
     */
    @ApiOperation("获取音乐配置")
    @GetMapping("/music")
    public Result<Map<String, Object>> getMusicConfig() {
        try {
            File configFile = new File(getConfigFile());
            System.out.println("[Music Config] 配置文件路径: " + configFile.getAbsolutePath());
            System.out.println("[Music Config] 文件是否存在: " + configFile.exists());

            Map<String, Object> allConfig = readConfig();
            @SuppressWarnings("unchecked")
            Map<String, Object> musicConfig = (Map<String, Object>) allConfig.getOrDefault("music", new HashMap<>());
            // 确保有playlist字段
            if (!musicConfig.containsKey("playlist")) {
                musicConfig.put("playlist", new java.util.ArrayList<>());
            }
            System.out.println("[Music Config] 返回配置: " + musicConfig);
            return Result.success(musicConfig);
        } catch (Exception e) {
            System.err.println("[Music Config] 读取失败: " + e.getMessage());
            return Result.success(new HashMap<>());
        }
    }

    /**
     * 保存音乐配置
     */
    @ApiOperation("保存音乐配置")
    @PostMapping("/music")
    public Result<Void> saveMusicConfig(@RequestBody Map<String, Object> musicConfig) {
        try {
            Map<String, Object> allConfig = readConfig();
            allConfig.put("music", musicConfig);
            writeConfig(allConfig);
            return Result.success("保存成功", null);
        } catch (Exception e) {
            return Result.error("保存失败: " + e.getMessage());
        }
    }

    /**
     * 添加歌曲到播放列表
     */
    @ApiOperation("添加歌曲")
    @PostMapping("/music/add")
    @SuppressWarnings("unchecked")
    public Result<Void> addMusic(@RequestBody Map<String, Object> music) {
        try {
            Map<String, Object> allConfig = readConfig();
            Map<String, Object> musicConfig = (Map<String, Object>) allConfig.getOrDefault("music", new HashMap<>());
            java.util.List<Map<String, Object>> playlist = (java.util.List<Map<String, Object>>) musicConfig.getOrDefault("playlist", new java.util.ArrayList<>());
            playlist.add(music);
            musicConfig.put("playlist", playlist);
            allConfig.put("music", musicConfig);
            writeConfig(allConfig);
            return Result.success("添加成功", null);
        } catch (Exception e) {
            return Result.error("添加失败: " + e.getMessage());
        }
    }

    /**
     * 删除歌曲
     */
    @ApiOperation("删除歌曲")
    @DeleteMapping("/music/{index}")
    @SuppressWarnings("unchecked")
    public Result<Void> removeMusic(@PathVariable int index) {
        try {
            Map<String, Object> allConfig = readConfig();
            Map<String, Object> musicConfig = (Map<String, Object>) allConfig.getOrDefault("music", new HashMap<>());
            java.util.List<Map<String, Object>> playlist = (java.util.List<Map<String, Object>>) musicConfig.getOrDefault("playlist", new java.util.ArrayList<>());
            if (index >= 0 && index < playlist.size()) {
                playlist.remove(index);
                musicConfig.put("playlist", playlist);
                allConfig.put("music", musicConfig);
                writeConfig(allConfig);
                return Result.success("删除成功", null);
            }
            return Result.error("索引无效");
        } catch (Exception e) {
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    /**
     * 读取配置文件
     */
    private Map<String, Object> readConfig() throws IOException {
        File file = new File(getConfigFile());
        if (!file.exists()) {
            return new HashMap<>();
        }
        return objectMapper.readValue(file, Map.class);
    }

    /**
     * 写入配置文件
     */
    private void writeConfig(Map<String, Object> config) throws IOException {
        File file = new File(getConfigFile());
        File parentDir = file.getParentFile();
        if (parentDir != null && !parentDir.exists()) {
            parentDir.mkdirs();
        }
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, config);
    }
}
