package com.lab.ai.rag;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Supabase向量检索服务
 * 使用pgvector进行语义搜索
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupabaseVectorSearchService {

    @Qualifier("supabaseJdbcTemplate")
    private final JdbcTemplate supabaseJdbcTemplate;
    private final EmbeddingService embeddingService;

    /**
     * 向量搜索结果
     */
    @Data
    public static class PaperSearchResult {
        /**
         * Supabase中的ID
         */
        private Long id;

        /**
         * 本地MySQL中的ID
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
         * 方法名称
         */
        private String methodName;

        /**
         * 方法描述
         */
        private String methodDescription;

        /**
         * 方法类别
         */
        private String methodCategory;

        /**
         * 关键创新点
         */
        private String keyInnovations;

        /**
         * 相似度 (0-1)
         */
        private Double similarity;

        /**
         * 使用次数
         */
        private Integer usageCount;
        /**
         * AI分析内容（用于RAG上下文）
         */
        private String aiAnalysis;
    }

    /**
     * 根据查询文本搜索相关论文
     *
     * @param query 查询文本
     * @param topK  返回结果数量
     * @return 搜索结果列表
     */
    public List<PaperSearchResult> searchPapers(String query, int topK) {
        try {
            // 1. 将查询文本向量化
            float[] queryEmbedding = embeddingService.embed(query);

            // 2. 执行向量相似度搜索
            String sql = String.format("""
                SELECT
                    id, local_id, title, abstract, authors,
                    method_name, method_description, method_category, key_innovations,
                    usage_count, ai_analysis,
                    1 - (embedding <=> '%s') as similarity
                FROM ai_paper
                WHERE embedding IS NOT NULL
                ORDER BY embedding <=> '%s'
                LIMIT %d
                """, vectorToString(queryEmbedding), vectorToString(queryEmbedding), topK);

            return supabaseJdbcTemplate.query(sql, new PaperSearchResultMapper());

        } catch (Exception e) {
            log.error("向量搜索失败: query={}", query, e);
            throw new RuntimeException("向量搜索失败: " + e.getMessage());
        }
    }

    /**
     * 根据查询文本搜索相关论文（带相似度阈值过滤）
     *
     * @param query             查询文本
     * @param topK              返回结果数量
     * @param similarityThreshold 相似度阈值
     * @return 搜索结果列表
     */
    public List<PaperSearchResult> searchPapersWithThreshold(String query, int topK, double similarityThreshold) {
        List<PaperSearchResult> results = searchPapers(query, topK * 2); // 多取一些
        return results.stream()
                .filter(r -> r.getSimilarity() >= similarityThreshold)
                .limit(topK)
                .toList();
    }

    /**
     * 根据方法类别搜索论文
     *
     * @param category 方法类别
     * @param topK     返回结果数量
     * @return 搜索结果列表
     */
    public List<PaperSearchResult> searchByCategory(String category, int topK) {
        try {
            String sql = """
                SELECT
                    id, local_id, title, abstract, authors,
                    method_name, method_description, method_category, key_innovations,
                    usage_count, ai_analysis,
                    1.0 as similarity
                FROM ai_paper
                WHERE method_category = ?
                ORDER BY usage_count DESC
                LIMIT ?
                """;

            return supabaseJdbcTemplate.query(sql, new PaperSearchResultMapper(), category, topK);

        } catch (Exception e) {
            log.error("按类别搜索失败: category={}", category, e);
            throw new RuntimeException("按类别搜索失败: " + e.getMessage());
        }
    }

    /**
     * 根据代码分析结果搜索相关论文
     *
     * @param modelType 模型类型
     * @param taskType  任务类型
     * @param topK      返回结果数量
     * @return 搜索结果列表
     */
    public List<PaperSearchResult> searchByCodeAnalysis(String modelType, String taskType, int topK) {
        // 构建查询文本
        String query = String.format("%s %s model improvement architecture",
                modelType != null ? modelType : "",
                taskType != null ? taskType : "");

        return searchPapers(query, topK);
    }

    /**
     * 搜索文档块（用于更细粒度的RAG）
     *
     * @param query 查询文本
     * @param topK  返回结果数量
     * @return 文档块内容列表
     */
    public List<String> searchDocumentChunks(String query, int topK) {
        try {
            float[] queryEmbedding = embeddingService.embed(query);

            String sql = String.format("""
                SELECT content
                FROM ai_document_chunk
                WHERE embedding IS NOT NULL
                ORDER BY embedding <=> '%s'
                LIMIT %d
                """, vectorToString(queryEmbedding), topK);

            return supabaseJdbcTemplate.query(sql,
                    (rs, rowNum) -> rs.getString("content"));

        } catch (Exception e) {
            log.error("搜索文档块失败: query={}", query, e);
            throw new RuntimeException("搜索文档块失败: " + e.getMessage());
        }
    }

    /**
     * 将向量数组转换为PostgreSQL向量字符串格式
     * pgvector格式: '[0.1,0.2,0.3,...]' (无空格)
     */
    private String vectorToString(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vector[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * 结果映射器
     */
    private static class PaperSearchResultMapper implements RowMapper<PaperSearchResult> {
        @Override
        public PaperSearchResult mapRow(ResultSet rs, int rowNum) throws SQLException {
            PaperSearchResult result = new PaperSearchResult();
            result.setId(rs.getLong("id"));
            result.setLocalId(getLong(rs, "local_id"));
            result.setTitle(rs.getString("title"));
            result.setAbstractText(rs.getString("abstract"));
            result.setAuthors(rs.getString("authors"));
            result.setMethodName(rs.getString("method_name"));
            result.setMethodDescription(rs.getString("method_description"));
            result.setMethodCategory(rs.getString("method_category"));
            result.setKeyInnovations(rs.getString("key_innovations"));
            result.setSimilarity(rs.getDouble("similarity"));
            result.setUsageCount(getInt(rs, "usage_count"));
            result.setAiAnalysis(rs.getString("ai_analysis"));
            return result;
        }

        private Long getLong(ResultSet rs, String columnName) throws SQLException {
            long value = rs.getLong(columnName);
            return rs.wasNull() ? null : value;
        }

        private Integer getInt(ResultSet rs, String columnName) throws SQLException {
            int value = rs.getInt(columnName);
            return rs.wasNull() ? 0 : value;
        }
    }
}
