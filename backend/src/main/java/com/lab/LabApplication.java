package com.lab;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 实验室协作平台主启动类
 *
 * @author lab
 * @since 2024-01-14
 */
@SpringBootApplication
@MapperScan({"com.lab.mapper", "com.lab.ai.mapper"})
@EnableScheduling
@ConfigurationPropertiesScan
public class LabApplication {

    public static void main(String[] args) {
        SpringApplication.run(LabApplication.class, args);
        System.out.println("\n" +
                "======================================\n" +
                "实验室协作平台启动成功！\n" +
                "API文档地址: http://localhost:8080/doc.html\n" +
                "======================================\n");
    }
}
