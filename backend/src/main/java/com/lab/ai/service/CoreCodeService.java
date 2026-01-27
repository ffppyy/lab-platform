package com.lab.ai.service;

import com.lab.ai.dto.CoreCode;
import com.lab.ai.rag.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 核心代码服务
 * 负责保存AI提取的核心代码并生成向量
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoreCodeService {

    @Qualifier("supabaseJdbcTemplate")
    private final JdbcTemplate supabaseJdbcTemplate;

    private final EmbeddingService embeddingService;

    /**
     * 保存核心代码列表（生成向量后保存）
     *
     * @param userId    用户ID
     * @param coreCodes 核心代码列表
     * @param relatedPaperId 关联的论文ID（可选）
     */
    public void saveCoreCodes(Long userId, List<CoreCode> coreCodes, Long relatedPaperId) {
        if (coreCodes == null || coreCodes.isEmpty()) {
            log.warn("核心代码列表为空，跳过保存");
            return;
        }

        for (CoreCode coreCode : coreCodes) {
            try {
                saveCoreCode(userId, coreCode, relatedPaperId);
            } catch (Exception e) {
                log.error("保存核心代码失败: {}", coreCode.getDescription(), e);
            }
        }

        log.info("保存核心代码完成: userId={}, count={}", userId, coreCodes.size());
    }

    /**
     * 保存单个核心代码
     */
    private void saveCoreCode(Long userId, CoreCode coreCode, Long relatedPaperId) {
        // 生成向量
        String textForEmbedding = coreCode.getDescription() + "\n" + coreCode.getCode();
        float[] embedding = embeddingService.embed(textForEmbedding);

        String sql = """
            INSERT INTO ai_core_code (user_id, description, code_text, embedding, related_paper_id)
            VALUES (?, ?, ?, ?::vector, ?)
            """;

        supabaseJdbcTemplate.update(sql,
                userId,
                coreCode.getDescription(),
                coreCode.getCode(),
                vectorToArray(embedding),
                relatedPaperId
        );

        log.debug("保存核心代码成功: description={}", coreCode.getDescription());
    }

    /**
     * 根据查询向量检索相关核心代码
     *
     * @param userId 用户ID
     * @param query  查询文本
     * @param limit  返回数量限制
     * @return 相关核心代码列表
     */
    public List<CoreCode> searchRelevantCodes(Long userId, String query, int limit) {
        // 生成查询向量
        float[] queryEmbedding = embeddingService.embed(query);

        String sql = """
            SELECT id, description, code_text, related_paper_id,
                   1 - (embedding <=> ?::vector) as similarity
            FROM ai_core_code
            WHERE user_id = ?
            ORDER BY embedding <=> ?::vector
            LIMIT ?
            """;

        return supabaseJdbcTemplate.query(sql,
                (rs, rowNum) -> {
                    CoreCode code = new CoreCode();
                    code.setDescription(rs.getString("description"));
                    code.setCode(rs.getString("code_text"));
                    return code;
                },
                vectorToArray(queryEmbedding),
                userId,
                vectorToArray(queryEmbedding),
                limit
        );
    }

    /**
     * 将float数组转换为PostgreSQL向量数组格式
     */
    private String vectorToArray(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vector[i]);
        }
        sb.append("]");
        return sb.toString();
    }
}
