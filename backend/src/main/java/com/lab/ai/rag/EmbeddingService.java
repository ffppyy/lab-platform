package com.lab.ai.rag;

import com.lab.ai.config.LLMConfig;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文本向量化服务
 * 使用Embedding模型将文本转换为向量
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmbeddingService {

    private final EmbeddingModel embeddingModel;

    /**
     * 向量维度（智谱AI embedding-2: 1024维）
     */
    public static final int EMBEDDING_DIMENSION = 1024;

    /**
     * 将单段文本向量化
     *
     * @param text 输入文本
     * @return 向量
     */
    public float[] embed(String text) {
        if (text == null || text.trim().isEmpty()) {
            throw new IllegalArgumentException("输入文本不能为空");
        }

        try {
            Response<Embedding> response = embeddingModel.embed(text);
            Embedding embedding = response.content();
            return embedding.vector();
        } catch (Exception e) {
            log.error("文本向量化失败", e);
            throw new RuntimeException("文本向量化失败: " + e.getMessage());
        }
    }

    /**
     * 批量向量化
     *
     * @param texts 输入文本列表
     * @return 向量列表
     */
    public List<float[]> embedBatch(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            throw new IllegalArgumentException("输入文本列表不能为空");
        }

        try {
            return texts.stream()
                    .map(this::embed)
                    .toList();
        } catch (Exception e) {
            log.error("批量向量化失败", e);
            throw new RuntimeException("批量向量化失败: " + e.getMessage());
        }
    }

    /**
     * 为论文生成综合向量
     * 组合标题、摘要、方法描述等信息
     *
     * @param title           标题
     * @param abstractText    摘要
     * @param methodDesc      方法描述
     * @param keyInnovations  关键创新点
     * @return 向量
     */
    public float[] embedPaper(String title, String abstractText, String methodDesc, String keyInnovations) {
        StringBuilder combinedText = new StringBuilder();

        if (title != null && !title.isEmpty()) {
            combinedText.append("标题: ").append(title).append("\n");
        }
        if (abstractText != null && !abstractText.isEmpty()) {
            combinedText.append("摘要: ").append(abstractText).append("\n");
        }
        if (methodDesc != null && !methodDesc.isEmpty()) {
            combinedText.append("方法: ").append(methodDesc).append("\n");
        }
        if (keyInnovations != null && !keyInnovations.isEmpty()) {
            combinedText.append("创新点: ").append(keyInnovations);
        }

        return embed(combinedText.toString());
    }

    /**
     * 计算余弦相似度
     *
     * @param vec1 向量1
     * @param vec2 向量2
     * @return 相似度 (0-1)
     */
    public double cosineSimilarity(float[] vec1, float[] vec2) {
        if (vec1.length != vec2.length) {
            throw new IllegalArgumentException("向量维度不一致");
        }

        double dotProduct = 0;
        double norm1 = 0;
        double norm2 = 0;

        for (int i = 0; i < vec1.length; i++) {
            dotProduct += vec1[i] * vec2[i];
            norm1 += vec1[i] * vec1[i];
            norm2 += vec2[i] * vec2[i];
        }

        return dotProduct / (Math.sqrt(norm1) * Math.sqrt(norm2));
    }
}
