package com.lab.controller;

import com.lab.common.Result;
import com.lab.service.WeatherService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;

/**
 * 天气控制器
 *
 * @author lab
 */
@Api(tags = "天气服务")
@RestController
@RequestMapping("/weather")
@RequiredArgsConstructor
@CrossOrigin
public class WeatherController {

    private final WeatherService weatherService;

    @Value("${weather.enabled:true}")
    private boolean weatherEnabled;

    /**
     * 获取天气配置（是否启用）
     */
    @ApiOperation("获取天气配置")
    @GetMapping("/config")
    public Result<Map<String, Object>> getConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put("enabled", weatherEnabled);
        return Result.success(config);
    }

    /**
     * 根据客户端 IP 获取天气
     */
    @ApiOperation("根据IP获取天气")
    @GetMapping
    public Result<Map<String, Object>> getWeather(HttpServletRequest request) {
        if (!weatherEnabled) {
            return Result.error("天气功能已禁用");
        }
        String ip = getClientIp(request);
        Map<String, Object> weather = weatherService.getWeatherByIp(ip);
        return Result.success(weather);
    }

    /**
     * 根据城市名称获取天气
     */
    @ApiOperation("根据城市获取天气")
    @GetMapping("/city")
    public Result<Map<String, Object>> getWeatherByCity(@RequestParam String city) {
        if (!weatherEnabled) {
            return Result.error("天气功能已禁用");
        }
        Map<String, Object> weather = weatherService.getWeatherByCity(city);
        return Result.success(weather);
    }

    /**
     * 获取客户端真实 IP
     */
    private String getClientIp(HttpServletRequest request) {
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
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }

        // 多个代理的情况，取第一个 IP
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }

        return ip;
    }
}
