package com.lab.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步配置
 * 启用 @Async 支持，配置自定义线程池以优化内存使用
 *
 * @author lab
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * 异步任务线程池
     * 优化内存使用，限制最大线程数
     */
    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        // 核心线程数: 低配服务器使用较小值
        executor.setCorePoolSize(4);
        // 最大线程数: 限制为8，避免内存浪费
        executor.setMaxPoolSize(8);
        // 队列容量
        executor.setQueueCapacity(100);
        // 线程名前缀
        executor.setThreadNamePrefix("async-");
        // 拒绝策略: 由调用线程执行，避免任务丢失
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 线程空闲时间
        executor.setKeepAliveSeconds(60);
        // 允许核心线程超时回收，节省内存
        executor.setAllowCoreThreadTimeOut(true);
        // 等待所有任务完成后才关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 等待时间
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }
}
