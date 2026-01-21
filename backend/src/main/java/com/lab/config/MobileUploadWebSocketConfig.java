package com.lab.config;

import com.lab.websocket.MobileUploadWebSocketHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean;

import javax.annotation.Resource;

/**
 * 移动端上传 WebSocket 配置
 *
 * @author lab
 */
@Configuration
@EnableWebSocket
public class MobileUploadWebSocketConfig implements WebSocketConfigurer {

    @Resource
    private MobileUploadWebSocketHandler mobileUploadWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(mobileUploadWebSocketHandler, "/ws/mobile-upload")
                .setAllowedOrigins("*");
    }

    @Bean
    public ServletServerContainerFactoryBean mobileUploadWebSocketContainer() {
        ServletServerContainerFactoryBean container = new ServletServerContainerFactoryBean();
        container.setMaxTextMessageBufferSize(8192);
        container.setMaxBinaryMessageBufferSize(8192);
        return container;
    }
}
