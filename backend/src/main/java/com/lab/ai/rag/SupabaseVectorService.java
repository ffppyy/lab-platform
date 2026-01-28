package com.lab.ai.rag;

import com.lab.ai.config.SupabaseConfig;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Supabase向量存储服务
 * 负责将向量数据存储到Supabase PostgreSQL
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SupabaseVectorService {

    @Qualifier("supabaseJdbcTemplate")
    private final JdbcTemplate supabaseJdbcTemplate;

    /**
     * 保存论文向量
     *
     * @param paperId         论文ID（本地MySQL中的ID）
     * @param title           标题
     * @param abstractText    摘要
     * @param authors         作者
     * @param venue           发表场所
     * @param year            年份
     * @param methodName      方法名称
     * @param methodDesc      方法描述
     * @param methodCategory  方法类别
     * @param keyInnovations  关键创新点
     * @param aiAnalysis      AI分析内容
     * @param embedding       向量
     * @return 保存后的记录ID
     */
    public Long savePaper(Long paperId, String title, String abstractText, String authors,
                          String venue, Integer year, String methodName, String methodDesc,
                          String methodCategory, String keyInnovations, String aiAnalysis, float[] embedding) {
        try {
            // 检查是否已存在
            Long existingId = findPaperByLocalId(paperId);
            if (existingId != null) {
                // 更新现有记录（包括AI分析）
                updatePaperWithAnalysis(existingId, aiAnalysis, embedding);
                log.info("更新论文向量: paperId={}, supabaseId={}", paperId, existingId);
                return existingId;
            }

            // 插入新记录（包含AI分析）
            String sql = """
                INSERT INTO ai_paper (
                    local_id, title, abstract, authors, venue, year,
                    method_name, method_description, method_category, key_innovations, ai_analysis,
                    embedding
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?::vector)
                RETURNING id
                """;

            Long id = supabaseJdbcTemplate.queryForObject(sql,
                    (rs, rowNum) -> rs.getLong("id"),
                    paperId, title, abstractText, authors, venue, year,
                    methodName, methodDesc, methodCategory, keyInnovations, aiAnalysis,
                    vectorToArray(embedding)
            );

            log.info("保存论文向量成功: paperId={}, supabaseId={}", paperId, id);
            return id;

        } catch (Exception e) {
            log.error("保存论文向量失败: paperId={}", paperId, e);
            throw new RuntimeException("保存论文向量失败: " + e.getMessage());
        }
    }

    /**
     * 保存文档块向量（用于细粒度RAG检索）
     *
     * @param paperId     论文ID（Supabase中的ID）
     * @param content     内容
     * @param chunkType   块类型（abstract, method, introduction等）
     * @param embedding   向量
     * @return 保存后的记录ID
     */
    public Long saveDocumentChunk(Long paperId, String content, String chunkType, float[] embedding) {
        try {
            String sql = """
                INSERT INTO ai_document_chunk (
                    paper_id, content, chunk_type, embedding
                ) VALUES (?, ?, ?, ?)
                RETURNING id
                """;

            List<Long> result = supabaseJdbcTemplate.query(sql,
                    (rs, rowNum) -> rs.getLong("id"),
                    paperId, content, chunkType, vectorToArray(embedding)
            );

            Long id = result.isEmpty() ? null : result.get(0);
            log.info("保存文档块向量成功: paperId={}, chunkType={}, id={}", paperId, chunkType, id);
            return id;

        } catch (Exception e) {
            log.error("保存文档块向量失败: paperId={}", paperId, e);
            throw new RuntimeException("保存文档块向量失败: " + e.getMessage());
        }
    }

    /**
     * 更新论文向量
     */
    public void updatePaperVector(Long supabaseId, float[] embedding) {
        try {
            String sql = "UPDATE ai_paper SET embedding = ? WHERE id = ?";
            int rows = supabaseJdbcTemplate.update(sql, vectorToArray(embedding), supabaseId);
            log.info("更新论文向量: id={}, rows={}", supabaseId, rows);
        } catch (Exception e) {
            log.error("更新论文向量失败: id={}", supabaseId, e);
            throw new RuntimeException("更新论文向量失败: " + e.getMessage());
        }
    }

    /**
     * 更新论文（包含AI分析）
     */
    public void updatePaperWithAnalysis(Long supabaseId, String aiAnalysis, float[] embedding) {
        try {
            String sql = "UPDATE ai_paper SET ai_analysis = ?, embedding = ? WHERE id = ?";
            int rows = supabaseJdbcTemplate.update(sql, aiAnalysis, vectorToArray(embedding), supabaseId);
            log.info("更新论文AI分析和向量: id={}, rows={}", supabaseId, rows);
        } catch (Exception e) {
            log.error("更新论文AI分析和向量失败: id={}", supabaseId, e);
            throw new RuntimeException("更新论文AI分析和向量失败: " + e.getMessage());
        }
    }

    /**
     * 删除论文（包括向量）
     */
    public void deletePaper(Long supabaseId) {
        try {
            // 先删除关联的文档块
            supabaseJdbcTemplate.update("DELETE FROM ai_document_chunk WHERE paper_id = ?", supabaseId);
            // 删除论文
            supabaseJdbcTemplate.update("DELETE FROM ai_paper WHERE id = ?", supabaseId);
            log.info("删除论文成功: id={}", supabaseId);
        } catch (Exception e) {
            log.error("删除论文失败: id={}", supabaseId, e);
            throw new RuntimeException("删除论文失败: " + e.getMessage());
        }
    }

    /**
     * 根据本地论文ID查找Supabase中的ID
     */
    public Long findPaperByLocalId(Long localPaperId) {
        try {
            String sql = "SELECT id FROM ai_paper WHERE local_id = ?";
            List<Long> result = supabaseJdbcTemplate.query(sql,
                    (rs, rowNum) -> rs.getLong("id"),
                    localPaperId);
            return result.isEmpty() ? null : result.get(0);
        } catch (Exception e) {
            log.error("查找论文失败: localPaperId={}", localPaperId, e);
            return null;
        }
    }

    /**
     * 增加论文使用次数
     */
    public void incrementUsageCount(Long supabaseId) {
        try {
            String sql = "UPDATE ai_paper SET usage_count = usage_count + 1 WHERE id = ?";
            supabaseJdbcTemplate.update(sql, supabaseId);
        } catch (Exception e) {
            log.error("增加使用次数失败: id={}", supabaseId, e);
        }
    }

    /**
     * 将float数组转换为PostgreSQL向量格式字符串
     * pgvector使用文本格式: '[0.1,0.2,0.3,...]' (无空格)
     */
    private Object vectorToArray(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vector[i]);
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * 获取所有论文列表
     */
    public List<PaperInfo> getAllPapers() {
        try {
            String sql = """
                SELECT
                    id, local_id, title, abstract, authors, venue, year,
                    method_name, method_description, method_category, key_innovations, ai_analysis,
                    usage_count
                FROM ai_paper
                ORDER BY id DESC
                """;

            return supabaseJdbcTemplate.query(sql, (rs, rowNum) -> {
                PaperInfo info = new PaperInfo();
                info.setId(rs.getLong("local_id"));  // 返回 MySQL 中的 ID
                info.setTitle(rs.getString("title"));
                info.setAbstractText(rs.getString("abstract"));
                info.setAuthors(rs.getString("authors"));
                info.setVenue(rs.getString("venue"));
                info.setYear(getInt(rs, "year"));
                info.setMethodName(rs.getString("method_name"));
                info.setMethodDescription(rs.getString("method_description"));
                info.setMethodCategory(rs.getString("method_category"));
                info.setKeyInnovations(rs.getString("key_innovations"));
                info.setAiAnalysis(rs.getString("ai_analysis"));
                info.setUsageCount(getInt(rs, "usage_count"));
                return info;
            });
        } catch (Exception e) {
            log.error("获取论文列表失败", e);
            return List.of();
        }
    }

    /**
     * 按类别获取论文
     */
    public List<PaperInfo> getPapersByCategory(String category) {
        try {
            String sql = """
                SELECT
                    id, local_id, title, abstract, authors, venue, year,
                    method_name, method_description, method_category, key_innovations, ai_analysis,
                    usage_count
                FROM ai_paper
                WHERE method_category = ?
                ORDER BY id DESC
                """;

            return supabaseJdbcTemplate.query(sql, (rs, rowNum) -> {
                PaperInfo info = new PaperInfo();
                info.setId(rs.getLong("local_id"));
                info.setTitle(rs.getString("title"));
                info.setAbstractText(rs.getString("abstract"));
                info.setAuthors(rs.getString("authors"));
                info.setVenue(rs.getString("venue"));
                info.setYear(getInt(rs, "year"));
                info.setMethodName(rs.getString("method_name"));
                info.setMethodDescription(rs.getString("method_description"));
                info.setMethodCategory(rs.getString("method_category"));
                info.setKeyInnovations(rs.getString("key_innovations"));
                info.setAiAnalysis(rs.getString("ai_analysis"));
                info.setUsageCount(getInt(rs, "usage_count"));
                return info;
            }, category);
        } catch (Exception e) {
            log.error("按类别获取论文失败: category={}", category, e);
            return List.of();
        }
    }

    /**
     * 根据 local_id 获取论文详情
     */
    public PaperInfo getPaperByLocalId(Long localId) {
        try {
            String sql = """
                SELECT
                    id, local_id, title, abstract, authors, venue, year,
                    method_name, method_description, method_category, key_innovations, ai_analysis,
                    usage_count
                FROM ai_paper
                WHERE local_id = ?
                """;

            List<PaperInfo> result = supabaseJdbcTemplate.query(sql, (rs, rowNum) -> {
                PaperInfo info = new PaperInfo();
                info.setId(rs.getLong("local_id"));
                info.setTitle(rs.getString("title"));
                info.setAbstractText(rs.getString("abstract"));
                info.setAuthors(rs.getString("authors"));
                info.setVenue(rs.getString("venue"));
                info.setYear(getInt(rs, "year"));
                info.setMethodName(rs.getString("method_name"));
                info.setMethodDescription(rs.getString("method_description"));
                info.setMethodCategory(rs.getString("method_category"));
                info.setKeyInnovations(rs.getString("key_innovations"));
                info.setAiAnalysis(rs.getString("ai_analysis"));
                info.setUsageCount(getInt(rs, "usage_count"));
                return info;
            }, localId);
            return result.isEmpty() ? null : result.get(0);
        } catch (Exception e) {
            log.error("获取论文详情失败: localId={}", localId, e);
            return null;
        }
    }

    /**
     * 删除论文（根据 local_id）
     */
    public boolean deletePaperByLocalId(Long localId) {
        try {
            Long supabaseId = findPaperByLocalId(localId);
            if (supabaseId != null) {
                deletePaper(supabaseId);
                return true;
            }
            return false;
        } catch (Exception e) {
            log.error("删除论文失败: localId={}", localId, e);
            return false;
        }
    }

    /**
     * 增加论文使用次数（根据 local_id）
     */
    public void incrementUsageCountByLocalId(Long localId) {
        try {
            String sql = "UPDATE ai_paper SET usage_count = usage_count + 1 WHERE local_id = ?";
            supabaseJdbcTemplate.update(sql, localId);
        } catch (Exception e) {
            log.error("增加使用次数失败: localId={}", localId, e);
        }
    }

    private Integer getInt(java.sql.ResultSet rs, String columnName) throws java.sql.SQLException {
        int value = rs.getInt(columnName);
        return rs.wasNull() ? null : value;
    }

    /**
     * 获取向量维度
     */
    public int getVectorDimension() {
        return EmbeddingService.EMBEDDING_DIMENSION;
    }


    /**
     * 保存代码分析结果到 ai_core_code 表
     *
     * @param userId 用户ID
     * @param description 代码描述
     * @param codeText 代码文本
     * @param embedding 向量
     * @param relatedPaperId 关联论文ID
     * @return 保存后的记录ID
     */
    public Long saveCoreCode(Long userId, String description, String codeText,
                             float[] embedding, Long relatedPaperId) {
        try {
            String sql = """
                INSERT INTO ai_core_code (
                    user_id, description, code_text, embedding, related_paper_id
                ) VALUES (?, ?, ?, ?::vector, ?)
                RETURNING id
                """;

            Long id = supabaseJdbcTemplate.queryForObject(sql,
                    (rs, rowNum) -> rs.getLong("id"),
                    userId, description, codeText, vectorToArray(embedding), relatedPaperId
            );

            log.info("保存代码分析成功: userId={}, relatedPaperId={}, id={}", userId, relatedPaperId, id);
            return id;

        } catch (Exception e) {
            log.error("保存代码分析失败: userId={}, relatedPaperId={}", userId, relatedPaperId, e);
            throw new RuntimeException("保存代码分析失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户的所有代码分析记录
     */
    public List<CoreCodeInfo> getUserCoreCodes(Long userId) {
        try {
            String sql = """
                SELECT
                    id, user_id, description, code_text, related_paper_id, created_at
                FROM ai_core_code
                WHERE user_id = ?
                ORDER BY created_at DESC
                """;

            return supabaseJdbcTemplate.query(sql, (rs, rowNum) -> {
                CoreCodeInfo info = new CoreCodeInfo();
                info.setId(rs.getLong("id"));
                info.setUserId(rs.getLong("user_id"));
                info.setDescription(rs.getString("description"));
                info.setCodeText(rs.getString("code_text"));
                info.setRelatedPaperId(getLong(rs, "related_paper_id"));
                info.setCreatedAt(rs.getTimestamp("created_at"));
                return info;
            }, userId);
        } catch (Exception e) {
            log.error("获取用户代码分析记录失败: userId={}", userId, e);
            return List.of();
        }
    }

    /**
     * 根据论文ID获取相关的代码分析记录
     */
    public List<CoreCodeInfo> getCoreCodesByPaperId(Long paperId) {
        try {
            String sql = """
                SELECT
                    id, user_id, description, code_text, related_paper_id, created_at
                FROM ai_core_code
                WHERE related_paper_id = ?
                ORDER BY created_at DESC
                """;

            return supabaseJdbcTemplate.query(sql, (rs, rowNum) -> {
                CoreCodeInfo info = new CoreCodeInfo();
                info.setId(rs.getLong("id"));
                info.setUserId(rs.getLong("user_id"));
                info.setDescription(rs.getString("description"));
                info.setCodeText(rs.getString("code_text"));
                info.setRelatedPaperId(getLong(rs, "related_paper_id"));
                info.setCreatedAt(rs.getTimestamp("created_at"));
                return info;
            }, paperId);
        } catch (Exception e) {
            log.error("获取论文相关代码分析记录失败: paperId={}", paperId, e);
            return List.of();
        }
    }

    private Long getLong(java.sql.ResultSet rs, String columnName) throws java.sql.SQLException {
        long value = rs.getLong(columnName);
        return rs.wasNull() ? null : value;
    }

    /**
     * 论文信息 DTO
     */
    @Data
    public static class PaperInfo {
        private Long id;
        private String title;
        private String abstractText;
        private String authors;
        private String venue;
        private Integer year;
        private String methodName;
        private String methodDescription;
        private String methodCategory;
        private String keyInnovations;
        private String aiAnalysis;
        private Integer usageCount;
    }

    /**
     * 代码分析信息 DTO
     */
    @Data
    public static class CoreCodeInfo {
        private Long id;
        private Long userId;
        private String description;
        private String codeText;
        private Long relatedPaperId;
        private java.sql.Timestamp createdAt;
    }
}

