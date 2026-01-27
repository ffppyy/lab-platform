package com.lab.ai.controller;

import com.lab.ai.rag.SupabaseRAGService;
import com.lab.ai.rag.SupabaseVectorSearchService;
import com.lab.ai.rag.EmbeddingService;
import com.lab.ai.rag.SupabaseVectorService;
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
 * RAG API控制器
 * 提供检索增强生成相关接口
 */
@Slf4j
@Api(tags = "RAG检索增强生成")
@RestController
@RequestMapping("/ai/rag")
@RequiredArgsConstructor
public class RAGController {

    private final SupabaseRAGService ragService;
    private final SupabaseVectorSearchService vectorSearchService;
    private final SupabaseVectorService vectorService;
    private final EmbeddingService embeddingService;

    // ==================== RAG问答接口 ====================

    @ApiOperation("RAG智能问答")
    @PostMapping("/query")
    public Result<SupabaseRAGService.RAGResponse> query(@RequestBody QueryRequest request) {
        try {
            log.info("RAG问答请求: {}", request.getQuestion());
            SupabaseRAGService.RAGResponse response = ragService.query(request.getQuestion());
            return Result.success(response);
        } catch (Exception e) {
            log.error("RAG问答失败", e);
            return Result.error("RAG问答失败: " + e.getMessage());
        }
    }

    // ==================== 向量搜索接口 ====================

    @ApiOperation("向量搜索论文")
    @GetMapping("/search")
    public Result<List<SupabaseVectorSearchService.PaperSearchResult>> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int topK) {
        try {
            log.info("向量搜索: query={}, topK={}", query, topK);
            List<SupabaseVectorSearchService.PaperSearchResult> results =
                    vectorSearchService.searchPapers(query, topK);
            return Result.success(results);
        } catch (Exception e) {
            log.error("向量搜索失败", e);
            return Result.error("向量搜索失败: " + e.getMessage());
        }
    }

    @ApiOperation("按类别搜索论文")
    @GetMapping("/search/category")
    public Result<List<SupabaseVectorSearchService.PaperSearchResult>> searchByCategory(
            @RequestParam String category,
            @RequestParam(defaultValue = "10") int topK) {
        try {
            log.info("按类别搜索: category={}", category);
            List<SupabaseVectorSearchService.PaperSearchResult> results =
                    vectorSearchService.searchByCategory(category, topK);
            return Result.success(results);
        } catch (Exception e) {
            log.error("按类别搜索失败", e);
            return Result.error("按类别搜索失败: " + e.getMessage());
        }
    }

    // ==================== 代码改进接口 ====================

    @ApiOperation("RAG代码改进")
    @PostMapping("/improve-code")
    public Result<SupabaseRAGService.CodeImprovementResult> improveCode(
            @RequestBody CodeImproveRequest request) {
        try {
            log.info("RAG代码改进: goal={}", request.getGoal());
            SupabaseRAGService.CodeImprovementResult result =
                    ragService.improveCode(request.getCode(), request.getGoal());
            return Result.success(result);
        } catch (Exception e) {
            log.error("RAG代码改进失败", e);
            return Result.error("RAG代码改进失败: " + e.getMessage());
        }
    }

    // ==================== 论文向量化接口 ====================

    @ApiOperation("上传论文并向量化")
    @PostMapping("/papers/vectorize")
    public Result<VectorizeResponse> vectorizePaper(@RequestBody VectorizeRequest request) {
        try {
            log.info("向量化论文: {}", request.getTitle());

            // 1. 生成向量
            float[] embedding = embeddingService.embedPaper(
                    request.getTitle(),
                    request.getAbstractText(),
                    request.getMethodDesc(),
                    request.getKeyInnovations()
            );

            // 2. 保存到Supabase
            Long supabaseId = vectorService.savePaper(
                    request.getLocalId(),
                    request.getTitle(),
                    request.getAbstractText(),
                    request.getAuthors(),
                    request.getVenue(),
                    request.getYear(),
                    request.getMethodName(),
                    request.getMethodDesc(),
                    request.getMethodCategory(),
                    request.getKeyInnovations(),
                    null,  // AI analysis
                    embedding
            );

            VectorizeResponse response = new VectorizeResponse();
            response.setSuccess(true);
            response.setSupabaseId(supabaseId);
            response.setVectorDimension(embedding.length);

            return Result.success(response);

        } catch (Exception e) {
            log.error("向量化失败", e);
            return Result.error("向量化失败: " + e.getMessage());
        }
    }

    @ApiOperation("删除论文向量")
    @DeleteMapping("/papers/{supabaseId}")
    public Result<Void> deletePaperVector(@PathVariable Long supabaseId) {
        try {
            vectorService.deletePaper(supabaseId);
            return Result.success();
        } catch (Exception e) {
            log.error("删除论文向量失败", e);
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    // ==================== 请求DTO ====================

    @Data
    public static class QueryRequest {
        /**
         * 用户问题
         */
        private String question;
    }

    @Data
    public static class CodeImproveRequest {
        /**
         * 原始代码
         */
        private String code;

        /**
         * 改进目标
         */
        private String goal;
    }

    @Data
    public static class VectorizeRequest {
        /**
         * 本地论文ID
         */
        private Long localId;

        /**
         * 标题
         */
        private String title;

        /**
         * 摘要
         */
        private String abstractText;

        /**
         * 作者
         */
        private String authors;

        /**
         * 发表场所
         */
        private String venue;

        /**
         * 年份
         */
        private Integer year;

        /**
         * 方法名称
         */
        private String methodName;

        /**
         * 方法描述
         */
        private String methodDesc;

        /**
         * 方法类别
         */
        private String methodCategory;

        /**
         * 关键创新点
         */
        private String keyInnovations;
    }

    @Data
    public static class VectorizeResponse {
        /**
         * 是否成功
         */
        private Boolean success;

        /**
         * Supabase中的ID
         */
        private Long supabaseId;

        /**
         * 向量维度
         */
        private Integer vectorDimension;

        /**
         * 错误信息
         */
        private String error;
    }
}
