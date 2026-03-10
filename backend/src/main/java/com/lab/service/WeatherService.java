package com.lab.service;

import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 天气服务
 * 使用高德地图 API 获取天气信息
 *
 * @author lab
 */
@Slf4j
@Service
public class WeatherService {

    @Value("${weather.amap.key:}")
    private String amapKey;

    // 简单的缓存，避免频繁调用 API（缓存24小时）
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private static final long CACHE_DURATION = 24 * 60 * 60 * 1000; // 24小时

    /**
     * 根据 IP 地址获取天气信息
     */
    public Map<String, Object> getWeatherByIp(String ip) {
        try {
            // 1. 先通过 IP 获取城市信息
            Map<String, Object> locationInfo = getLocationByIp(ip);
            if (locationInfo == null || locationInfo.get("adcode") == null) {
                return getDefaultWeather("未知");
            }

            String adcode = (String) locationInfo.get("adcode");
            String city = (String) locationInfo.get("city");

            // 2. 检查缓存
            CacheEntry cached = cache.get(adcode);
            if (cached != null && !cached.isExpired()) {
                return cached.data;
            }

            // 3. 获取天气信息
            Map<String, Object> weather = getWeatherByAdcode(adcode);
            if (weather != null) {
                weather.put("city", city);
                weather.put("ip", ip);
                // 缓存结果
                cache.put(adcode, new CacheEntry(weather));
                return weather;
            }

            return getDefaultWeather(city);
        } catch (Exception e) {
            log.error("获取天气信息失败: {}", e.getMessage());
            return getDefaultWeather("未知");
        }
    }

    /**
     * 根据城市名称获取天气
     */
    public Map<String, Object> getWeatherByCity(String cityName) {
        try {
            // 检查缓存
            CacheEntry cached = cache.get("city_" + cityName);
            if (cached != null && !cached.isExpired()) {
                return cached.data;
            }

            // 使用高德地理编码获取 adcode
            String geoUrl = "https://restapi.amap.com/v3/geocode/geo";
            Map<String, Object> geoParams = new HashMap<>();
            geoParams.put("key", amapKey);
            geoParams.put("address", cityName);

            String geoResponse = HttpUtil.get(geoUrl, geoParams, 5000);
            JSONObject geoJson = JSONUtil.parseObj(geoResponse);

            if (!"1".equals(geoJson.getStr("status"))) {
                return getDefaultWeather(cityName);
            }

            String adcode = geoJson.getJSONArray("geocodes")
                    .getJSONObject(0)
                    .getStr("adcode");

            Map<String, Object> weather = getWeatherByAdcode(adcode);
            if (weather != null) {
                weather.put("city", cityName);
                cache.put("city_" + cityName, new CacheEntry(weather));
                return weather;
            }

            return getDefaultWeather(cityName);
        } catch (Exception e) {
            log.error("根据城市获取天气失败: {}", e.getMessage());
            return getDefaultWeather(cityName);
        }
    }

    /**
     * 通过 IP 获取位置信息（使用高德 IP 定位）
     */
    private Map<String, Object> getLocationByIp(String ip) {
        try {
            // 如果是本地 IP，使用默认城市
            if (isLocalIp(ip)) {
                Map<String, Object> defaultLocation = new HashMap<>();
                defaultLocation.put("city", "北京");
                defaultLocation.put("adcode", "110000");
                return defaultLocation;
            }

            String url = "https://restapi.amap.com/v3/ip";
            Map<String, Object> params = new HashMap<>();
            params.put("key", amapKey);
            params.put("ip", ip);

            String response = HttpUtil.get(url, params, 5000);
            JSONObject json = JSONUtil.parseObj(response);

            if (!"1".equals(json.getStr("status"))) {
                log.warn("IP定位失败: {}", json.getStr("info"));
                // 返回默认位置
                Map<String, Object> defaultLocation = new HashMap<>();
                defaultLocation.put("city", "北京");
                defaultLocation.put("adcode", "110000");
                return defaultLocation;
            }

            Map<String, Object> location = new HashMap<>();
            location.put("city", json.getStr("city"));
            location.put("province", json.getStr("province"));
            location.put("adcode", json.getStr("adcode"));

            return location;
        } catch (Exception e) {
            log.error("IP定位失败: {}", e.getMessage());
            // 返回默认位置
            Map<String, Object> defaultLocation = new HashMap<>();
            defaultLocation.put("city", "北京");
            defaultLocation.put("adcode", "110000");
            return defaultLocation;
        }
    }

    /**
     * 根据城市编码获取天气信息
     */
    private Map<String, Object> getWeatherByAdcode(String adcode) {
        try {
            String url = "https://restapi.amap.com/v3/weather/weatherInfo";
            Map<String, Object> params = new HashMap<>();
            params.put("key", amapKey);
            params.put("city", adcode);
            params.put("extensions", "base"); // base=实况天气, all=预报天气

            String response = HttpUtil.get(url, params, 5000);
            JSONObject json = JSONUtil.parseObj(response);

            if (!"1".equals(json.getStr("status"))) {
                log.warn("获取天气失败: {}", json.getStr("info"));
                return null;
            }

            cn.hutool.json.JSONArray lives = json.getJSONArray("lives");
            if (lives == null || lives.isEmpty()) {
                log.warn("天气数据为空: lives数组不存在或为空");
                return null;
            }
            JSONObject liveWeather = lives.getJSONObject(0);
            if (liveWeather == null) {
                log.warn("天气数据为空: lives[0]为null");
                return null;
            }

            Map<String, Object> weather = new HashMap<>();
            weather.put("weather", liveWeather.getStr("weather"));           // 天气现象
            weather.put("temperature", liveWeather.getStr("temperature"));   // 温度
            weather.put("humidity", liveWeather.getStr("humidity"));         // 湿度
            weather.put("windDirection", liveWeather.getStr("winddirection")); // 风向
            weather.put("windPower", liveWeather.getStr("windpower"));       // 风力
            weather.put("reportTime", liveWeather.getStr("reporttime"));     // 发布时间
            weather.put("province", liveWeather.getStr("province"));
            weather.put("city", liveWeather.getStr("city"));
            weather.put("icon", getWeatherIcon(liveWeather.getStr("weather")));

            return weather;
        } catch (Exception e) {
            log.error("获取天气数据失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 判断是否为本地 IP
     */
    private boolean isLocalIp(String ip) {
        return ip == null || ip.isEmpty() ||
               ip.equals("127.0.0.1") ||
               ip.equals("0:0:0:0:0:0:0:1") ||
               ip.startsWith("192.168.") ||
               ip.startsWith("10.") ||
               ip.startsWith("172.");
    }

    /**
     * 根据天气描述获取图标
     */
    private String getWeatherIcon(String weather) {
        if (weather == null) return "☀️";

        if (weather.contains("晴")) return "☀️";
        if (weather.contains("云") || weather.contains("阴")) return "☁️";
        if (weather.contains("雨")) {
            if (weather.contains("雷")) return "⛈️";
            if (weather.contains("大") || weather.contains("暴")) return "🌧️";
            return "🌦️";
        }
        if (weather.contains("雪")) return "❄️";
        if (weather.contains("雾") || weather.contains("霾")) return "🌫️";
        if (weather.contains("风")) return "💨";

        return "🌤️";
    }

    /**
     * 获取默认天气（当 API 失败时使用）
     */
    private Map<String, Object> getDefaultWeather(String city) {
        Map<String, Object> weather = new HashMap<>();
        weather.put("weather", "晴");
        weather.put("temperature", "--");
        weather.put("humidity", "--");
        weather.put("windDirection", "--");
        weather.put("windPower", "--");
        weather.put("city", city != null ? city : "未知");
        weather.put("icon", "☀️");
        weather.put("error", true);
        return weather;
    }

    /**
     * 缓存条目
     */
    private static class CacheEntry {
        final Map<String, Object> data;
        final long timestamp;

        CacheEntry(Map<String, Object> data) {
            this.data = data;
            this.timestamp = System.currentTimeMillis();
        }

        boolean isExpired() {
            return System.currentTimeMillis() - timestamp > CACHE_DURATION;
        }
    }
}
