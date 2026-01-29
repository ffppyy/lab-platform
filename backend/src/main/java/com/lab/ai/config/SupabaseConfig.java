package com.lab.ai.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/**
 * Supabase配置类
 * 用于连接Supabase PostgreSQL数据库（向量数据库）
 */
@Configuration
public class SupabaseConfig {

    /**
     * Supabase配置属性
     */
    @Data
    @ConfigurationProperties(prefix = "ai.supabase")
    public static class SupabaseProperties {
        /**
         * Supabase项目URL
         */
        private String url;

        /**
         * 数据库端口
         */
        private Integer port = 5432;

        /**
         * 数据库名称
         */
        private String database = "postgres";

        /**
         * 用户名
         */
        private String username = "postgres";

        /**
         * 密码
         */
        private String password;
    }

    /**
     * 创建Supabase属性Bean
     */
    @Bean
    @ConfigurationProperties(prefix = "ai.supabase")
    public SupabaseProperties supabaseProperties() {
        return new SupabaseProperties();
    }

    /**
     * 创建Supabase数据源Bean
     */
    @Bean(name = "supabaseDataSource")
    public DataSource supabaseDataSource(SupabaseProperties properties) {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setUrl(buildJdbcUrl(properties));
        dataSource.setUsername(properties.getUsername());
        dataSource.setPassword(properties.getPassword());
        return dataSource;
    }

    /**
     * 创建Supabase JdbcTemplate Bean
     */
    @Bean(name = "supabaseJdbcTemplate")
    public JdbcTemplate supabaseJdbcTemplate(@Qualifier("supabaseDataSource") DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    /**
     * 构建JDBC连接URL
     */
    private String buildJdbcUrl(SupabaseProperties properties) {
        if (properties.getUrl() == null || properties.getUrl().isEmpty()) {
            throw new IllegalArgumentException("Supabase URL不能为空");
        }

        // 移除可能的https://或http://前缀
        String host = properties.getUrl().replace("https://", "").replace("http://", "");
        // 移除尾部的斜杠
        host = host.endsWith("/") ? host.substring(0, host.length() - 1) : host;

        // Supabase数据库地址需要db.前缀
        // 如果用户输入的是 xxx.supabase.co，自动转换为 db.xxx.supabase.co
        // Transaction Pooler主机(.pooler.supabase.com)不需要db.前缀
        if (!host.startsWith("db.") && host.contains(".supabase.co") && !host.contains(".pooler.supabase.com")) {
            host = "db." + host;
        }

        return String.format("jdbc:postgresql://%s:%d/%s", host, properties.getPort(), properties.getDatabase());
    }
}
