package com.lab.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 实验室平台配置属性
 *
 * @author lab
 */
@Data
@ConfigurationProperties(prefix = "lab")
public class LabProperties {

    /**
     * 注册配置
     */
    private Register register = new Register();

    /**
     * 游客模式配置
     */
    private Guest guest = new Guest();

    /**
     * 站点配置
     */
    private Site site = new Site();

    @Data
    public static class Register {
        /**
         * 注册口令
         */
        private String inviteCode;

        /**
         * 是否开启注册
         */
        private boolean enabled = true;
    }

    @Data
    public static class Guest {
        /**
         * 是否开启游客模式
         * 开启后所有页面可浏览，但收藏/评论等操作需登录
         */
        private boolean enabled = false;
    }

    @Data
    public static class Site {
        /**
         * 建站日期
         */
        private String startDate;
    }
}
