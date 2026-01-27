package com.lab.ai.controller;

import com.lab.ai.dto.CodeAnalysisResponse;
import com.lab.ai.dto.PaperUploadResponse;
import com.lab.ai.dto.PaperCodeInfo;
import com.lab.ai.dto.CodeImproveRequest;
import com.lab.ai.dto.CodeImproveResult;
import com.lab.ai.entity.AiPaper;
import com.lab.ai.mapper.AiPaperMapper;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorService;
import com.lab.ai.service.CodeAnalysisService;
import com.lab.ai.service.CodeGenerationService;
import com.lab.ai.service.PaperAnalysisService;
import com.lab.ai.service.PaperRetrievalService;
import com.lab.ai.service.PaperCodeService;
import com.lab.ai.service.CodeImproveService;
import com.lab.common.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * AI Agent API控制器
 */
@Slf4j
@Api(tags = "AI助手")
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AIController {

    private final PaperAnalysisService paperAnalysisService;
    private final CodeAnalysisService codeAnalysisService;
    private final CodeGenerationService codeGenerationService;
    private final PaperRetrievalService paperRetrievalService;
    private final AiPaperMapper paperMapper;
    private final EmbeddingService embeddingService;
    private final SupabaseVectorService supabaseVectorService;
    private final PaperCodeService paperCodeService;
    private final CodeImproveService codeImproveService;

    // ==================== 论文相关接口 ====================

    @ApiOperation("上传并解析论文")
    @PostMapping("/papers/upload")
    public Result<PaperUploadResponse> uploadPaper(@RequestParam("file") MultipartFile file) {
        try {
            log.info("开始解析论文: {}", file.getOriginalFilename());

            // 1. 解析论文
            PaperAnalysisService.PaperAnalysisResult analysis = paperAnalysisService.analyzePaper(file);

            // 2. 生成唯一ID（使用时间戳）
            Long localId = System.currentTimeMillis();

            log.info("论文解析完成，localId: {}, 标题: {}", localId, analysis.getTitle());

            // 3. 向量化并保存到Supabase
            float[] embedding = embeddingService.embedPaper(
                    analysis.getTitle(),
                    analysis.getAbstractText(),
                    analysis.getMethodDescription(),
                    analysis.getKeyInnovations()
            );

            Long supabaseId = supabaseVectorService.savePaper(
                    localId,
                    analysis.getTitle(),
                    analysis.getAbstractText(),
                    analysis.getAuthors(),
                    analysis.getVenue(),
                    analysis.getYear(),
                    analysis.getMethodName(),
                    analysis.getMethodDescription(),
                    analysis.getMethodCategory(),
                    analysis.getKeyInnovations(),
                    null,  // AI analysis
                    embedding
            );

            log.info("论文向量化成功: localId={}, supabaseId={}", localId, supabaseId);

            return Result.success(PaperUploadResponse.success(analysis, localId));

        } catch (Exception e) {
            log.error("论文上传失败", e);
            return Result.error(e.getMessage());
        }
    }

    @ApiOperation("获取论文列表")
    @GetMapping("/papers")
    public Result<List<AiPaper>> getPapers(
            @RequestParam(required = false) String category) {
        try {
            List<SupabaseVectorService.PaperInfo> papers;
            if (category != null && !category.isEmpty()) {
                papers = supabaseVectorService.getPapersByCategory(category);
            } else {
                papers = supabaseVectorService.getAllPapers();
            }
            return Result.success(papers.stream().map(this::toAiPaper).toList());
        } catch (Exception e) {
            log.error("获取论文列表失败", e);
            return Result.error("获取论文列表失败");
        }
    }

    @ApiOperation("获取论文详情")
    @GetMapping("/papers/{id}")
    public Result<AiPaper> getPaper(@PathVariable Long id) {
        SupabaseVectorService.PaperInfo info = supabaseVectorService.getPaperByLocalId(id);
        if (info == null) {
            return Result.error("论文不存在");
        }

        // 增加使用次数
        supabaseVectorService.incrementUsageCountByLocalId(id);

        return Result.success(toAiPaper(info));
    }

/**
 * 删除论文接口
 * 根据论文ID删除对应的论文记录
 *
 * @param id 论文ID，通过路径变量传递
 * @return 返回操作结果，成功时返回success状态
 */
    @ApiOperation("删除论文")
    @DeleteMapping("/papers/{id}")
    public Result<Void> deletePaper(@PathVariable Long id) {
        boolean deleted = supabaseVectorService.deletePaperByLocalId(id);
        if (deleted) {
            return Result.success();
        }
        return Result.error("论文不存在");
    }

    @ApiOperation("根据模型类型检索相关论文")
    @GetMapping("/papers/search/by-model")
    public Result<List<PaperRetrievalService.PaperMatch>> searchByModelType(
            @RequestParam String modelType) {
        List<PaperRetrievalService.PaperMatch> papers = paperRetrievalService.searchByModelType(modelType);
        return Result.success(papers);
    }

    // ==================== 论文代码管理接口 ====================

    @ApiOperation("上传论文参考代码")
    @PostMapping("/papers/{paperId}/code/upload")
    public Result<PaperCodeInfo> uploadPaperCode(
            @PathVariable Long paperId,
            @RequestParam("file") MultipartFile file) {
        try {
            log.info("上传论文代码: paperId={}, file={}", paperId, file.getOriginalFilename());
            PaperCodeInfo info = paperCodeService.uploadCode(paperId, file);
            return Result.success(info);
        } catch (Exception e) {
            log.error("上传论文代码失败", e);
            return Result.error("上传失败: " + e.getMessage());
        }
    }

    @ApiOperation("获取论文代码信息")
    @GetMapping("/papers/{paperId}/code")
    public Result<PaperCodeInfo> getPaperCode(@PathVariable Long paperId) {
        try {
            PaperCodeInfo info = paperCodeService.getPaperCode(paperId);
            if (info == null) {
                return Result.error("论文代码不存在");
            }
            return Result.success(info);
        } catch (Exception e) {
            log.error("获取论文代码失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @ApiOperation("删除论文代码")
    @DeleteMapping("/papers/{paperId}/code")
    public Result<Void> deletePaperCode(@PathVariable Long paperId) {
        try {
            boolean deleted = paperCodeService.deletePaperCode(paperId);
            if (deleted) {
                return Result.success();
            }
            return Result.error("论文代码不存在");
        } catch (Exception e) {
            log.error("删除论文代码失败", e);
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    // ==================== 代码分析接口 ====================

    @ApiOperation("分析代码")
    @PostMapping("/code/analyze")
    public Result<CodeAnalysisResponse> analyzeCode(@RequestBody CodeAnalyzeRequest request) {
        try {
            log.info("开始分析代码，长度: {}", request.getCode().length());

            CodeAnalysisService.CodeAnalysisResult result = codeAnalysisService.analyzeCode(
                    request.getCode(),
                    request.getFilePath()
            );

            if (!result.getSuccess()) {
                return Result.error(result.getError());
            }

            CodeAnalysisResponse response = CodeAnalysisResponse.success(result);

            // 获取改进建议
            CodeAnalysisService.ImprovementSuggestion suggestion =
                    codeAnalysisService.getSuggestion(request.getCode(), result);
            if (suggestion != null) {
                CodeAnalysisResponse.ImprovementSuggestion suggestionDto =
                        new CodeAnalysisResponse.ImprovementSuggestion();
                suggestionDto.setRecommendedCategory(suggestion.getRecommendedCategory());
                suggestionDto.setReason(suggestion.getReason());
                suggestionDto.setSpecificMethods(suggestion.getSpecificMethods());
                suggestionDto.setExpectedImprovement(suggestion.getExpectedImprovement());
                response.setSuggestion(suggestionDto);
            }

            return Result.success(response);

        } catch (Exception e) {
            log.error("代码分析失败", e);
            return Result.error(e.getMessage());
        }
    }

    // ==================== 代码生成接口 ====================

    @ApiOperation("根据论文方法生成改进代码")
    @PostMapping("/code/generate")
    public Result<CodeGenerationService.CodeGenerationResult> generateCode(
            @RequestBody CodeGenerateRequest request) {
        try {
            log.info("开始生成改进代码");

            CodeGenerationService.CodeGenerationResult result = codeGenerationService.generateCode(
                    request.getOriginalCode(),
                    request.getMethodDesc(),
                    request.getPaperTitle(),
                    request.getImprovementType()
            );

            return Result.success(result);

        } catch (Exception e) {
            log.error("代码生成失败", e);
            return Result.error("代码生成失败: " + e.getMessage());
        }
    }

    // ==================== 完整改进流程接口 ====================

    @ApiOperation("代码改进分析")
    @PostMapping("/improve/analyze")
    public Result<ImproveAnalysisResponse> improveAnalyze(@RequestBody ImproveAnalyzeRequest request) {
        try {
            // 1. 分析代码
            CodeAnalysisService.CodeAnalysisResult codeAnalysis =
                    codeAnalysisService.analyzeCode(request.getCode());

            // 2. 检索相关论文
            List<PaperRetrievalService.PaperMatch> papers =
                    paperRetrievalService.searchByCodeAnalysis(codeAnalysis);

            // 3. 生成建议
            CodeAnalysisService.ImprovementSuggestion suggestion =
                    codeAnalysisService.getSuggestion(request.getCode(), codeAnalysis);

            ImproveAnalysisResponse response = new ImproveAnalysisResponse();
            response.setCodeAnalysis(codeAnalysis);
            response.setRecommendedPapers(papers);
            response.setSuggestion(suggestion);

            return Result.success(response);

        } catch (Exception e) {
            log.error("改进分析失败", e);
            return Result.error("分析失败: " + e.getMessage());
        }
    }

    @ApiOperation("一键改进代码（新版：基于论文代码库）")
    @PostMapping("/improve/run")
    public Result<CodeImproveResult> improveRun(@RequestBody CodeImproveRequest request) {
        try {
            log.info("开始代码改进，语言: {}, 框架: {}", request.getLanguage(), request.getFramework());

            CodeImproveResult result = codeImproveService.improveCode(request);

            log.info("代码改进完成");
            return Result.success(result);

        } catch (Exception e) {
            log.error("代码改进失败", e);
            return Result.error("改进失败: " + e.getMessage());
        }
    }

    // ==================== 健康检查 ====================

    @ApiOperation("检查AI服务状态")
    @GetMapping("/health")
    public Result<HealthStatus> health() {
        HealthStatus status = new HealthStatus();
        status.setService("AI Agent");
        status.setStatus("ready");
        status.setFeatures(java.util.List.of(
                "paper-analysis",
                "code-analysis",
                "code-generation",
                "paper-retrieval",
                "paper-code-upload",
                "code-improve"
        ));
        return Result.success(status);
    }

    // ==================== 内部方法 ====================

    private AiPaper toPaper(PaperRetrievalService.PaperMatch match) {
        AiPaper paper = new AiPaper();
        paper.setId(match.getId());
        paper.setTitle(match.getTitle());
        paper.setAbstractText(match.getAbstractText());
        paper.setAuthors(match.getAuthors());
        paper.setMethodName(match.getMethodName());
        paper.setMethodDescription(match.getMethodDescription());
        paper.setMethodCategory(match.getMethodCategory());
        return paper;
    }

    private AiPaper toAiPaper(SupabaseVectorService.PaperInfo info) {
        AiPaper paper = new AiPaper();
        paper.setId(info.getId());
        paper.setTitle(info.getTitle());
        paper.setAbstractText(info.getAbstractText());
        paper.setAuthors(info.getAuthors());
        paper.setVenue(info.getVenue());
        paper.setYear(info.getYear());
        paper.setMethodName(info.getMethodName());
        paper.setMethodDescription(info.getMethodDescription());
        paper.setMethodCategory(info.getMethodCategory());
        paper.setKeyInnovations(info.getKeyInnovations());
        paper.setUsageCount(info.getUsageCount());
        return paper;
    }

    // ==================== 请求DTO ====================

    @Data
    public static class CodeAnalyzeRequest {
        private String code;
        private String filePath;
    }

    @Data
    public static class CodeGenerateRequest {
        private String originalCode;
        private String methodDesc;
        private String paperTitle;
        private String improvementType;
    }

    @Data
    public static class ImproveAnalyzeRequest {
        private String code;
    }

    @Data
    public static class ImproveRunRequest {
        private String code;
        private Long paperId;  // 可选：指定论文ID
    }

    @Data
    public static class ImproveAnalysisResponse {
        private CodeAnalysisService.CodeAnalysisResult codeAnalysis;
        private List<PaperRetrievalService.PaperMatch> recommendedPapers;
        private CodeAnalysisService.ImprovementSuggestion suggestion;
    }

    @Data
    public static class HealthStatus {
        private String service;
        private String status;
        private List<String> features;
    }
}
