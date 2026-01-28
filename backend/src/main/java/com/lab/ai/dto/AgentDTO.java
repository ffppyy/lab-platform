package com.lab.ai.dto;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

/**
 * 超级智能体 DTO
 */
public class AgentDTO {

    /**
     * 聊天请求
     */
    @Data
    public static class ChatRequest {
        /**
         * 用户消息
         */
        private String message;

        /**
         * 引用的文件ID列表
         */
        private List<String> fileIds;

        /**
         * 会话ID
         */
        private String sessionId;
    }

    /**
     * 继续改进请求
     */
    @Data
    public static class ContinueImproveRequest {
        private String sessionId;
        private Long paperId;
        private String message;
    }
}
