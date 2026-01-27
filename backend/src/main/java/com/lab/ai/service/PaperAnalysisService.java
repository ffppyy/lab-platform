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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 论文解析服务
 * 使用AI从PDF论文中提取方法、创新点等信息
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaperAnalysisService {

    // 静态初始化：禁用PDFBox字体扫描，避免字体文件损坏问题
    static {
        System.setProperty("org.apache.pdfbox.fontCache", "false");
    }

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

            // 智能提取核心内容：Abstract + 完整Method
            String coreContent = extractCoreContent(text);
            log.info("提取核心内容: 原文{}字符 -> 核心{}字符", text.length(), coreContent.length());

            return coreContent;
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
                    "abstract": "论文摘要（200字以内）",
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
     * 精准提取论文核心内容：摘要 + 完整方法
     */
    private String extractCoreContent(String fullText) {
        String abstractText = extractSection(fullText, "Abstract");

        // Method 可能的标题
        String methodText = null;
        String[] methodAliases = {"Method", "Methods", "Methodology", "Approach", "Model", "Our Method", "Our Approach", "Proposed Method"};
        for (String alias : methodAliases) {
            methodText = extractSection(fullText, alias);
            if (methodText != null && !methodText.isEmpty()) {
                break;
            }
        }

        // 都没找到，降级处理
        if (abstractText == null && methodText == null) {
            log.warn("未找到Abstract和Method章节，提取前8000字符");
            return fullText.substring(0, Math.min(fullText.length(), 8000));
        }

        StringBuilder result = new StringBuilder();
        if (abstractText != null && !abstractText.isEmpty()) {
            result.append("=== Abstract ===\n").append(abstractText).append("\n\n");
        }
        if (methodText != null && !methodText.isEmpty()) {
            result.append("=== Method ===\n").append(methodText);
        }

        log.info("提取到Abstract: {} 字符, Method: {} 字符",
                abstractText != null ? abstractText.length() : 0,
                methodText != null ? methodText.length() : 0);

        return result.toString();
    }

    /**
     * 提取指定章节的完整内容（不截断）
     */
    private String extractSection(String text, String sectionName) {
        // 匹配章节标题：# Method, 3. Method, Method 等
        Pattern pattern = Pattern.compile(
                "(?m)^\\s*(#{1,3}\\s*)?\\b" + Pattern.quote(sectionName) + "\\b\\s*$",
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = pattern.matcher(text);
        if (!matcher.find()) {
            return null;
        }

        int start = matcher.end();

        // 找下一个章节标题作为结束
        // 匹配：数字开头的章节 (3. xxx) 或 # 开头的标题 或 全大写的单词行
        Pattern nextPattern = Pattern.compile(
                "(?m)^\\s*(#{1,3}\\s*[A-Z]|\\d+\\.\\d*\\s+[A-Z]|[A-Z][A-Z\\s]{5,}\\s*$)"
        );

        Matcher nextMatcher = nextPattern.matcher(text.substring(start));
        int end = nextMatcher.find() ? start + nextMatcher.start() : text.length();

        return text.substring(start, end).trim();
    }

    /**
     * 解析AI返回的分析结果
     */
    private PaperAnalysisResult parseAnalysisResult(String result) {
        try {
            log.info("AI返回结果: {}", result);

            if (result == null || result.trim().isEmpty()) {
                throw new RuntimeException("AI返回结果为空");
            }

            // 提取JSON内容
            String jsonContent = result.trim();
            int jsonStart = result.indexOf("{");
            int jsonEnd = result.lastIndexOf("}");

            if (jsonStart < 0 || jsonEnd <= jsonStart) {
                throw new RuntimeException("AI返回内容中未找到有效的JSON格式");
            }

            jsonContent = result.substring(jsonStart, jsonEnd + 1);
            log.info("提取的JSON: {}", jsonContent);

            JSONObject json = JSON.parseObject(jsonContent);

            if (json == null) {
                throw new RuntimeException("JSON解析失败，结果为null");
            }

            PaperAnalysisResult analysis = new PaperAnalysisResult();
            analysis.setTitle(json.getString("title"));
            analysis.setAbstractText(json.getString("abstract"));
            analysis.setVenue(json.getString("venue"));
            analysis.setYear(json.getInteger("year"));
            analysis.setMethodName(json.getString("methodName"));
            analysis.setMethodDescription(json.getString("methodDescription"));
            analysis.setMethodCategory(json.getString("methodCategory"));
            analysis.setKeyInnovations(json.getString("keyInnovations"));

            return analysis;

        } catch (Exception e) {
            log.error("解析AI结果失败, 原始结果: [{}]", result, e);
            // 返回默认结果而不是抛异常
            PaperAnalysisResult fallback = new PaperAnalysisResult();
            fallback.setTitle("未知标题");
            fallback.setAbstractText("解析失败，无法提取摘要");
            fallback.setAuthors("未知作者");
            fallback.setVenue("未知会议/期刊");
            fallback.setYear(2024);
            fallback.setMethodName("未知方法");
            fallback.setMethodDescription("AI解析失败");
            fallback.setMethodCategory("other");
            fallback.setKeyInnovations("无");
            return fallback;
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
