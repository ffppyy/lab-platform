package com.lab.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lab.common.Result;
import com.lab.config.LabProperties;
import com.lab.entity.Music;
import com.lab.entity.MusicConfig;
import com.lab.mapper.MusicConfigMapper;
import com.lab.mapper.MusicMapper;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    private final LabProperties labProperties;
    private final MusicMapper musicMapper;
    private final MusicConfigMapper musicConfigMapper;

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
     * 获取音乐配置（从数据库）
     */
    @ApiOperation("获取音乐配置")
    @GetMapping("/music")
    public Result<Map<String, Object>> getMusicConfig() {
        Map<String, Object> result = new HashMap<>();

        // 获取播放列表
        List<Music> musicList = musicMapper.selectList(
            new LambdaQueryWrapper<Music>()
                .eq(Music::getIsEnabled, true)
                .orderByAsc(Music::getSortOrder)
        );

        List<Map<String, Object>> playlist = musicList.stream().map(m -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", m.getId());
            item.put("name", m.getName());
            item.put("url", m.getUrl());
            item.put("lyric", m.getLyric());
            return item;
        }).collect(Collectors.toList());

        result.put("playlist", playlist);

        // 获取配置项
        List<MusicConfig> configs = musicConfigMapper.selectList(null);
        for (MusicConfig config : configs) {
            if ("autoPlay".equals(config.getConfigKey())) {
                result.put("autoPlay", "true".equals(config.getConfigValue()));
            } else if ("showLyric".equals(config.getConfigKey())) {
                result.put("showLyric", "true".equals(config.getConfigValue()));
            } else if ("currentIndex".equals(config.getConfigKey())) {
                result.put("currentIndex", Integer.parseInt(config.getConfigValue()));
            }
        }

        // 设置默认值
        result.putIfAbsent("autoPlay", false);
        result.putIfAbsent("showLyric", false);
        result.putIfAbsent("currentIndex", 0);

        return Result.success(result);
    }

    /**
     * 保存音乐配置
     */
    @ApiOperation("保存音乐配置")
    @PostMapping("/music")
    public Result<Void> saveMusicConfig(@RequestBody Map<String, Object> musicConfig) {
        // 保存 autoPlay 配置
        if (musicConfig.containsKey("autoPlay")) {
            saveOrUpdateConfig("autoPlay", String.valueOf(musicConfig.get("autoPlay")));
        }
        // 保存 showLyric 配置
        if (musicConfig.containsKey("showLyric")) {
            saveOrUpdateConfig("showLyric", String.valueOf(musicConfig.get("showLyric")));
        }
        // 保存 currentIndex 配置
        if (musicConfig.containsKey("currentIndex")) {
            saveOrUpdateConfig("currentIndex", String.valueOf(musicConfig.get("currentIndex")));
        }

        return Result.success("保存成功", null);
    }

    /**
     * 添加歌曲到播放列表
     */
    @ApiOperation("添加歌曲")
    @PostMapping("/music/add")
    public Result<Music> addMusic(@RequestBody Music music) {
        // 获取当前最大排序号
        Integer maxSort = musicMapper.selectList(
            new LambdaQueryWrapper<Music>().orderByDesc(Music::getSortOrder).last("LIMIT 1")
        ).stream().findFirst().map(Music::getSortOrder).orElse(0);

        music.setSortOrder(maxSort + 1);
        music.setIsEnabled(true);
        musicMapper.insert(music);

        return Result.success("添加成功", music);
    }

    /**
     * 删除歌曲
     */
    @ApiOperation("删除歌曲")
    @DeleteMapping("/music/{id}")
    public Result<Void> removeMusic(@PathVariable Long id) {
        int rows = musicMapper.deleteById(id);
        if (rows > 0) {
            return Result.success("删除成功", null);
        }
        return Result.error("删除失败");
    }

    /**
     * 保存或更新配置项
     */
    private void saveOrUpdateConfig(String key, String value) {
        MusicConfig config = musicConfigMapper.selectOne(
            new LambdaQueryWrapper<MusicConfig>().eq(MusicConfig::getConfigKey, key)
        );

        if (config == null) {
            config = new MusicConfig();
            config.setConfigKey(key);
            config.setConfigValue(value);
            musicConfigMapper.insert(config);
        } else {
            config.setConfigValue(value);
            musicConfigMapper.updateById(config);
        }
    }
}
