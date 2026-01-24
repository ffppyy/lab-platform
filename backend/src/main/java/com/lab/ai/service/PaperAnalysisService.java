package com.lab.ai.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.lab.ai.config.LLMConfig;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * 论文解析服务
 * 使用AI从PDF论文中提取方法、创新点等信息
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaperAnalysisService {

    private final ChatLanguageModel chatLanguageModel;
    private final LLMConfig.LLMProperties llmProperties;

    /**
     * 论文存储目录
     */
    private static final String PAPER_STORAGE_DIR = System.getProperty("user.home") + "/lab-platform/papers";

    /**
     * 解析上传的论文PDF
     *
     * @param file PDF文件
     * @return 解析结果
     */
    public PaperAnalysisResult analyzePaper(MultipartFile file) {
        try {
            // 1. 保存PDF文件
            String pdfPath = savePdfFile(file);

            // 2. 提取PDF文本内容
            String textContent = extractTextFromPdf(pdfPath);

            // 3. 使用AI分析论文
            PaperAnalysisResult analysis = analyzeWithAI(textContent);

            // 4. 补充文件路径信息
            analysis.setPdfPath(pdfPath);
            analysis.setOriginalFileName(file.getOriginalFilename());

            log.info("论文解析完成: {}", analysis.getTitle());
            return analysis;

        } catch (Exception e) {
            log.error("论文解析失败", e);
            throw new RuntimeException("论文解析失败: " + e.getMessage());
        }
    }

    /**
     * 保存PDF文件
     */
    private String savePdfFile(MultipartFile file) throws IOException {
        // 创建存储目录
        Path storageDir = Path.of(PAPER_STORAGE_DIR);
        if (!Files.exists(storageDir)) {
            Files.createDirectories(storageDir);
        }

        // 生成唯一文件名
        String fileName = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();
        Path targetPath = storageDir.resolve(fileName);

        // 保存文件
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        return targetPath.toString();
    }

    /**
     * 从PDF提取文本内容
     */
    private String extractTextFromPdf(String pdfPath) {
        try (PDDocument document = PDDocument.load(new File(pdfPath))) {
            // 使用PDFTextStripper正确提取文本
            org.apache.pdfbox.text.PDFTextStripper stripper = new org.apache.pdfbox.text.PDFTextStripper();
            stripper.setSortByPosition(true);

            String text = stripper.getText(document);

            // 限制文本长度，避免超过LLM上下文限制
            int maxLength = 12000;
            if (text.length() > maxLength) {
                text = text.substring(0, maxLength);
                log.warn("PDF内容过长，截取前{}字符", maxLength);
            }

            return text;
        } catch (IOException e) {
            log.error("PDF文本提取失败", e);
            throw new RuntimeException("PDF文本提取失败: " + e.getMessage());
        }
    }

    /**
     * 使用AI分析论文内容
     */
    private PaperAnalysisResult analyzeWithAI(String textContent) {
        String prompt = buildAnalysisPrompt(textContent);

        String result = chatLanguageModel.generate(prompt);

        return parseAnalysisResult(result);
    }

    /**
     * 构建分析提示词
     */
    private String buildAnalysisPrompt(String textContent) {
        return """
                你是一个专业的学术论文分析助手。请分析以下论文内容，提取关键信息。

                【论文内容】
                %s

                请以JSON格式返回以下信息：
                {
                    "title": "论文标题",
                    "abstract": "论文摘要（100字以内）",
                    "authors": "作者列表",
                    "venue": "发表的会议或期刊",
                    "year": 发表年份,
                    "methodName": "提出的方法名称",
                    "methodDescription": "方法的详细描述（200字以内）",
                    "methodCategory": "方法类别，如：architecture(架构改进)、attention(注意力机制)、loss(损失函数)、optimizer(优化器)、training(训练技巧)、other(其他)",
                    "keyInnovations": "关键创新点，用分号分隔多个创新点"
                }

                请只返回JSON，不要包含其他内容。
                """.formatted(textContent);
    }

    /**
     * 解析AI返回的分析结果
     */
    private PaperAnalysisResult parseAnalysisResult(String result) {
        try {
            // 提取JSON内容
            String jsonContent = result;
            int jsonStart = result.indexOf("{");
            int jsonEnd = result.lastIndexOf("}");

            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                jsonContent = result.substring(jsonStart, jsonEnd + 1);
            }

            JSONObject json = JSON.parseObject(jsonContent);

            PaperAnalysisResult analysis = new PaperAnalysisResult();
            analysis.setTitle(json.getString("title"));
            analysis.setAbstractText(json.getString("abstract"));
            analysis.setAuthors(json.getString("authors"));
            analysis.setVenue(json.getString("venue"));
            analysis.setYear(json.getInteger("year"));
            analysis.setMethodName(json.getString("methodName"));
            analysis.setMethodDescription(json.getString("methodDescription"));
            analysis.setMethodCategory(json.getString("methodCategory"));
            analysis.setKeyInnovations(json.getString("keyInnovations"));

            return analysis;

        } catch (Exception e) {
            log.error("解析AI结果失败: {}", result, e);
            throw new RuntimeException("解析AI结果失败: " + e.getMessage());
        }
    }

    /**
     * 论文分析结果
     */
    @lombok.Data
    public static class PaperAnalysisResult {
        private String title;
        private String abstractText;  // abstract是Java关键字，改用abstractText
        private String authors;
        private String venue;
        private Integer year;
        private String methodName;
        private String methodDescription;
        private String methodCategory;
        private String keyInnovations;
        private String pdfPath;
        private String originalFileName;
    }
}
