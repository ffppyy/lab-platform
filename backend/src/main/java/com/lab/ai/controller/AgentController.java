package com.lab.ai.controller;

import com.lab.ai.dto.AgentDTO;
import com.lab.ai.service.AgentService;
import com.lab.ai.service.TempFileService;
import com.lab.service.TokenService;
import com.lab.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * 超级智能体控制器
 * 统一代码改进 + 智能问答入口
 */
@Slf4j
@Api(tags = "超级智能体")
@RestController
@RequestMapping("/ai/agent")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;
    private final TempFileService tempFileService;
    private final TokenService tokenService;

    /**
     * 超级智能体主对话接口（流式）
     */
    @ApiOperation("超级智能体对话")
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(
            @RequestBody AgentDTO.ChatRequest request,
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        Long userId = null;
        try {
            if (authorization != null && !authorization.isEmpty()) {
                String token = authorization.replace("Bearer ", "");
                userId = tokenService.getUserIdFromToken(token);
            }
        } catch (Exception e) {
            log.warn("无法获取用户ID: {}", e.getMessage());
        }

        return agentService.processChat(request, userId);
    }

    /**
     * 上传文件到临时存储
     */
    @ApiOperation("上传文件")
    @PostMapping("/upload")
    public Result<Map<String, Object>> uploadFiles(
            @RequestParam("files") MultipartFile[] files,
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        Long userId = null;
        try {
            if (authorization != null && !authorization.isEmpty()) {
                String token = authorization.replace("Bearer ", "");
                userId = tokenService.getUserIdFromToken(token);
            }
        } catch (Exception e) {
            log.warn("无法获取用户ID: {}", e.getMessage());
        }

        try {
            Map<String, Object> result = tempFileService.saveFiles(files, userId);
            return Result.success(result);
        } catch (Exception e) {
            log.error("上传文件失败", e);
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    /**
     * 删除临时文件
     */
    @ApiOperation("删除临时文件")
    @DeleteMapping("/files/{fileId}")
    public Result<Void> deleteFile(@PathVariable String fileId) {
        tempFileService.deleteFile(fileId);
        return Result.success();
    }

    /**
     * 用户选择论文后继续代码改进
     */
    @ApiOperation("选择论文后继续改进")
    @PostMapping(value = "/improve/continue", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter continueImprove(@RequestBody AgentDTO.ContinueImproveRequest request) {
        return agentService.continueImproveWithPaper(request);
    }
}
