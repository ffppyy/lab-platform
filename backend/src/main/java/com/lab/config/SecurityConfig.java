package com.lab.config;

import com.lab.filter.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security配置
 *
 * @author lab
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /**
     * 密码编码器
     */
    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * PasswordEncoder实例（兼容性）
     */
    @Bean
    public PasswordEncoder encoder() {
        return passwordEncoder();
    }

    /**
     * 安全过滤链
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // 配置 CORS
        http.cors();

        // 禁用 CSRF
        http.csrf().disable();

        // 配置会话管理为无状态
        http.sessionManagement()
            .sessionCreationPolicy(SessionCreationPolicy.STATELESS);

        // 配置请求授权
        http.authorizeHttpRequests(authz -> authz
            // 认证相关接口允许所有请求
            .antMatchers("/auth/**").permitAll()
            // AI接口允许所有请求
            .antMatchers("/ai/**").permitAll()
            // Swagger文档允许所有请求
            .antMatchers("/doc.html", "/webjars/**", "/swagger-resources/**", "/v2/api-docs/**", "/swagger-ui.html").permitAll()
            // 文件上传允许所有请求
            .antMatchers("/file/**").permitAll()
            // 手机扫码上传允许所有请求
            .antMatchers("/mobile-upload/**").permitAll()
            // WebSocket 允许所有请求（认证在消息中通过 userId 处理）
            .antMatchers("/ws/**").permitAll()
            // 更新日志允许公开访问（增删改在Controller中校验管理员权限）
            .antMatchers("/changelog/**").permitAll()
            // 游戏模块允许公开访问
            .antMatchers("/game/**").permitAll()
            // 站点配置允许公开访问
            .antMatchers("/config/**").permitAll()
            // 其他所有请求需要认证
            .anyRequest().authenticated()
        );

        // 添加 JWT 过滤器
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
