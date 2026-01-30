package com.lab.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * 数据源配置
 * 确保 MySQL 为主数据源，避免与 Supabase PostgreSQL 冲突
 */
@Configuration
public class DataSourceConfig {

    /**
     * 主数据源配置（MySQL）- 内存优化
     */
    @Primary
    @Bean
    @ConfigurationProperties(prefix = "spring.datasource.hikari")
    public DataSource primaryDataSource() {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setDriverClassName("com.mysql.cj.jdbc.Driver");
        dataSource.setJdbcUrl("jdbc:mysql://47.110.55.26:3306/lab_platform?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai");
        dataSource.setUsername("czk");
        dataSource.setPassword("A1029384756a");
        // 内存优化: 最小空闲连接 5 → 2
        dataSource.setMinimumIdle(2);
        // 内存优化: 最大连接数 20 → 10
        dataSource.setMaximumPoolSize(10);
        dataSource.setConnectionTimeout(30000);
        // 内存优化: 空闲超时 10分钟 → 5分钟
        dataSource.setIdleTimeout(300000);
        // 内存优化: 连接生命周期 30分钟 → 15分钟
        dataSource.setMaxLifetime(900000);
        return dataSource;
    }
}
