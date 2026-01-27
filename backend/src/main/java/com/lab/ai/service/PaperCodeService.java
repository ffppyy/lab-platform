package com.lab.ai.service;

import com.lab.ai.dto.CodeChunk;
import com.lab.ai.dto.PaperCodeInfo;
import com.lab.ai.rag.EmbeddingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 论文代码管理服务
 * 负责代码上传、解压、切块、向量化
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaperCodeService {

    @Qualifier("supabaseJdbcTemplate")
    private final JdbcTemplate supabaseJdbcTemplate;

    private final EmbeddingService embeddingService;

    /**
     * 代码存储目录
     */
    private static final String CODE_STORAGE_DIR = System.getProperty("user.home") + "/lab-platform/paper-codes";

    /**
     * 上传论文参考代码
     */
    public PaperCodeInfo uploadCode(Long paperId, MultipartFile file) {
        try {
            // 1. 创建存储目录
            Path paperDir = Path.of(CODE_STORAGE_DIR, paperId.toString());
            if (!Files.exists(paperDir)) {
                Files.createDirectories(paperDir);
            }

            // 2. 保存ZIP文件
            String originalFilename = file.getOriginalFilename();
            String fileName = UUID.randomUUID() + "_" + (originalFilename != null ? originalFilename : "code.zip");
            Path zipPath = paperDir.resolve("upload_" + fileName);
            Files.copy(file.getInputStream(), zipPath);

            // 3. 解压文件
            Path extractDir = paperDir.resolve("raw");
            if (!Files.exists(extractDir)) {
                Files.createDirectories(extractDir);
            }
            extractZip(zipPath, extractDir);

            // 4. 扫描代码文件
            List<java.io.File> codeFiles = scanCodeFiles(extractDir);
            log.info("找到 {} 个代码文件", codeFiles.size());

            // 5. 识别语言和框架
            String language = detectLanguage(codeFiles);
            String framework = detectFramework(codeFiles);

            // 6. 保存到数据库
            Long paperCodeId = savePaperCode(paperId, "upload", null, extractDir.toString(), language, framework);

            // 7. 异步索引代码
            indexCode(paperCodeId, extractDir, codeFiles);

            // 8. 返回结果
            PaperCodeInfo info = new PaperCodeInfo();
            info.setId(paperCodeId);
            info.setPaperId(paperId);
            info.setSourceType("upload");
            info.setStoragePath(extractDir.toString());
            info.setLanguage(language);
            info.setFramework(framework);
            info.setIsIndexed(false);
            info.setFileCount(codeFiles.size());
            info.setCreatedAt(LocalDateTime.now());

            log.info("论文代码上传成功: paperId={}, codeId={}", paperId, paperCodeId);
            return info;

        } catch (Exception e) {
            log.error("上传论文代码失败: paperId={}", paperId, e);
            throw new RuntimeException("上传论文代码失败: " + e.getMessage());
        }
    }

    /**
     * 索引代码（切块、向量化）
     */
    public void indexCode(Long paperCodeId, Path codeDir, List<java.io.File> codeFiles) {
        try {
            List<CodeChunk> chunks = new ArrayList<>();

            for (java.io.File codeFile : codeFiles) {
                String relativePath = codeDir.relativize(codeFile.toPath()).toString().replace("\\", "/");
                String content = Files.readString(codeFile.toPath());

                // 切块
                List<CodeChunk> fileChunks = chunkCode(content, relativePath);
                chunks.addAll(fileChunks);
            }

            log.info("代码切块完成: {} 个块", chunks.size());

            // 向量化并保存
            for (CodeChunk chunk : chunks) {
                saveCodeChunk(paperCodeId, chunk);
            }

            // 更新索引状态
            supabaseJdbcTemplate.update(
                "UPDATE ai_paper_code SET is_indexed = TRUE, updated_at = NOW() WHERE id = ?",
                paperCodeId
            );

            log.info("代码索引完成: paperCodeId={}, chunks={}", paperCodeId, chunks.size());

        } catch (Exception e) {
            log.error("索引代码失败: paperCodeId={}", paperCodeId, e);
        }
    }

    /**
     * 获取论文代码信息
     */
    public PaperCodeInfo getPaperCode(Long paperId) {
        try {
            String sql = """
                SELECT id, paper_id, source_type, source_url, storage_path,
                       language, framework, description, is_indexed, created_at
                FROM ai_paper_code
                WHERE paper_id = ?
                ORDER BY created_at DESC
                LIMIT 1
                """;

            return supabaseJdbcTemplate.query(sql, (rs, rowNum) -> {
                PaperCodeInfo info = new PaperCodeInfo();
                info.setId(rs.getLong("id"));
                info.setPaperId(rs.getLong("paper_id"));
                info.setSourceType(rs.getString("source_type"));
                info.setSourceUrl(rs.getString("source_url"));
                info.setStoragePath(rs.getString("storage_path"));
                info.setLanguage(rs.getString("language"));
                info.setFramework(rs.getString("framework"));
                info.setDescription(rs.getString("description"));
                info.setIsIndexed(rs.getBoolean("is_indexed"));
                info.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                return info;
            }, paperId).stream().findFirst().orElse(null);

        } catch (Exception e) {
            log.error("获取论文代码失败: paperId={}", paperId, e);
            return null;
        }
    }

    /**
     * 获取相关代码块（用于代码改进）
     */
    public List<CodeChunk> getRelevantChunks(Long paperId, String query, int limit) {
        try {
            // 先获取 paper_code_id
            PaperCodeInfo codeInfo = getPaperCode(paperId);
            if (codeInfo == null || !codeInfo.getIsIndexed()) {
                return List.of();
            }

            // 生成查询向量
            float[] queryEmbedding = embeddingService.embed(query);

            // 向量检索
            String sql = """
                SELECT id, paper_code_id, file_path, chunk_type, name, code_text, summary,
                       1 - (embedding <=> ?::vector) as similarity
                FROM ai_code_chunk
                WHERE paper_code_id = ?
                ORDER BY embedding <=> ?::vector
                LIMIT ?
                """;

            return supabaseJdbcTemplate.query(sql,
                (rs, rowNum) -> {
                    CodeChunk chunk = new CodeChunk();
                    chunk.setId(rs.getLong("id"));
                    chunk.setPaperCodeId(rs.getLong("paper_code_id"));
                    chunk.setFilePath(rs.getString("file_path"));
                    chunk.setChunkType(rs.getString("chunk_type"));
                    chunk.setName(rs.getString("name"));
                    chunk.setCodeText(rs.getString("code_text"));
                    chunk.setSummary(rs.getString("summary"));
                    return chunk;
                },
                vectorToArray(queryEmbedding),
                codeInfo.getId(),
                vectorToArray(queryEmbedding),
                limit
            );

        } catch (Exception e) {
            log.error("获取相关代码块失败: paperId={}", paperId, e);
            return List.of();
        }
    }

    /**
     * 删除论文代码
     */
    public boolean deletePaperCode(Long paperId) {
        try {
            Long paperCodeId = findPaperCodeId(paperId);
            if (paperCodeId == null) {
                return false;
            }

            // 删除代码块（CASCADE自动处理）
            supabaseJdbcTemplate.update("DELETE FROM ai_paper_code WHERE id = ?", paperCodeId);

            // 删除文件
            Path paperDir = Path.of(CODE_STORAGE_DIR, paperId.toString());
            if (Files.exists(paperDir)) {
                deleteDirectory(paperDir);
            }

            log.info("删除论文代码成功: paperId={}", paperId);
            return true;

        } catch (Exception e) {
            log.error("删除论文代码失败: paperId={}", paperId, e);
            return false;
        }
    }

    // ==================== 私有方法 ====================

    private Long savePaperCode(Long paperId, String sourceType, String sourceUrl,
                               String storagePath, String language, String framework) {
        String sql = """
            INSERT INTO ai_paper_code (paper_id, source_type, source_url, storage_path, language, framework)
            VALUES (?, ?, ?, ?, ?, ?)
            RETURNING id
            """;

        return supabaseJdbcTemplate.query(sql,
            (rs, rowNum) -> rs.getLong("id"),
            paperId, sourceType, sourceUrl, storagePath, language, framework
        ).get(0);
    }

    private void saveCodeChunk(Long paperCodeId, CodeChunk chunk) {
        try {
            // 生成摘要和向量
            String summary = chunk.getSummary();
            if (summary == null || summary.isEmpty()) {
                summary = chunk.getName() + " in " + chunk.getFilePath();
            }

            float[] embedding = embeddingService.embed(chunk.getCodeText() + "\n# " + summary);

            String sql = """
                INSERT INTO ai_code_chunk (paper_code_id, file_path, chunk_type, name, code_text, summary, embedding)
                VALUES (?, ?, ?, ?, ?, ?, ?::vector)
                """;

            supabaseJdbcTemplate.update(sql,
                paperCodeId,
                chunk.getFilePath(),
                chunk.getChunkType(),
                chunk.getName(),
                chunk.getCodeText(),
                summary,
                vectorToArray(embedding)
            );

        } catch (Exception e) {
            log.error("保存代码块失败: {}", chunk.getName(), e);
        }
    }

    private Long findPaperCodeId(Long paperId) {
        try {
            String sql = "SELECT id FROM ai_paper_code WHERE paper_id = ? LIMIT 1";
            List<Long> result = supabaseJdbcTemplate.query(sql,
                (rs, rowNum) -> rs.getLong("id"), paperId);
            return result.isEmpty() ? null : result.get(0);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 代码切块：按类和函数分割
     */
    private List<CodeChunk> chunkCode(String content, String filePath) {
        List<CodeChunk> chunks = new ArrayList<>();

        // Python代码切块
        if (filePath.endsWith(".py")) {
            chunks.addAll(chunkPythonCode(content, filePath));
        }

        // 如果没有找到任何块，将整个文件作为一个块
        if (chunks.isEmpty() && content.length() < 5000) {
            CodeChunk chunk = new CodeChunk();
            chunk.setFilePath(filePath);
            chunk.setChunkType("file");
            chunk.setName(getFileName(filePath));
            chunk.setCodeText(content);
            chunks.add(chunk);
        }

        return chunks;
    }

    /**
     * Python代码切块
     */
    private List<CodeChunk> chunkPythonCode(String content, String filePath) {
        List<CodeChunk> chunks = new ArrayList<>();

        // 匹配类定义
        Pattern classPattern = Pattern.compile("^class\\s+(\\w+)\\s*\\(([^)]*)\\):\\s*", Pattern.MULTILINE);
        Matcher classMatcher = classPattern.matcher(content);

        int lastEnd = 0;
        while (classMatcher.find()) {
            String className = classMatcher.group(1);
            int classStart = classMatcher.start();

            // 添加类之前的函数
            if (classStart > lastEnd) {
                String beforeClass = content.substring(lastEnd, classStart).trim();
                List<CodeChunk> funcChunks = extractFunctions(beforeClass, filePath);
                chunks.addAll(funcChunks);
            }

            // 找到类结束位置（下一个同级定义或文件末尾）
            int classEnd = findNextDefinition(content, classMatcher.end());
            String classContent = content.substring(classMatcher.start(), classEnd);

            CodeChunk chunk = new CodeChunk();
            chunk.setFilePath(filePath);
            chunk.setChunkType("class");
            chunk.setName(className);
            chunk.setCodeText(classContent.trim());
            chunk.setSummary("Python class: " + className);
            chunks.add(chunk);

            lastEnd = classEnd;
        }

        // 处理剩余的函数
        if (lastEnd < content.length()) {
            String remaining = content.substring(lastEnd).trim();
            List<CodeChunk> funcChunks = extractFunctions(remaining, filePath);
            chunks.addAll(funcChunks);
        }

        return chunks;
    }

    /**
     * 提取函数
     */
    private List<CodeChunk> extractFunctions(String content, String filePath) {
        List<CodeChunk> chunks = new ArrayList<>();

        Pattern funcPattern = Pattern.compile("^def\\s+(\\w+)\\s*\\(([^)]*)\\):", Pattern.MULTILINE);
        Matcher funcMatcher = funcPattern.matcher(content);

        int lastEnd = 0;
        while (funcMatcher.find()) {
            String funcName = funcMatcher.group(1);
            int funcStart = funcMatcher.start();

            int funcEnd = findNextDefinition(content, funcMatcher.end());
            String funcContent = content.substring(funcEnd).trim();
            // 只取函数体到下一个定义或一定长度
            funcEnd = Math.min(funcEnd, lastEnd + 2000);

            CodeChunk chunk = new CodeChunk();
            chunk.setFilePath(filePath);
            chunk.setChunkType("function");
            chunk.setName(funcName);
            chunk.setCodeText(funcContent);
            chunk.setSummary("Python function: " + funcName);
            chunks.add(chunk);

            lastEnd = funcMatcher.end();
        }

        return chunks;
    }

    /**
     * 找到下一个顶级定义的位置
     */
    private int findNextDefinition(String content, int start) {
        Pattern pattern = Pattern.compile("(?m)^\\s*(class|def)\\s+", Pattern.MULTILINE);
        Matcher matcher = pattern.matcher(content.substring(start));

        if (matcher.find()) {
            return start + matcher.start();
        }
        return content.length();
    }

    /**
     * 扫描代码文件
     */
    private List<java.io.File> scanCodeFiles(Path dir) throws Exception {
        List<java.io.File> codeFiles = new ArrayList<>();
        String[] extensions = {".py", ".java", ".cpp", ".c", ".h", ".js", ".ts"};

        Files.walk(dir)
            .filter(Files::isRegularFile)
            .forEach(p -> {
                for (String ext : extensions) {
                    if (p.toString().endsWith(ext)) {
                        codeFiles.add(p.toFile());
                        break;
                    }
                }
            });

        return codeFiles;
    }

    /**
     * 检测编程语言
     */
    private String detectLanguage(List<java.io.File> files) {
        if (files.isEmpty()) return "unknown";

        long pyCount = files.stream().filter(f -> f.getName().endsWith(".py")).count();
        long javaCount = files.stream().filter(f -> f.getName().endsWith(".java")).count();
        long cppCount = files.stream().filter(f -> f.getName().endsWith(".cpp") || f.getName().endsWith(".c")).count();

        if (pyCount > 0) return "python";
        if (javaCount > 0) return "java";
        if (cppCount > 0) return "cpp";
        return "unknown";
    }

    /**
     * 检测框架
     */
    private String detectFramework(List<java.io.File> files) {
        for (java.io.File file : files) {
            try {
                String content = Files.readString(file.toPath()).toLowerCase();
                if (content.contains("import torch") || content.contains("torch.")) {
                    return "pytorch";
                }
                if (content.contains("import tensorflow") || content.contains("tf.")) {
                    return "tensorflow";
                }
                if (content.contains("import paddle")) {
                    return "paddlepaddle";
                }
            } catch (Exception ignored) {
            }
        }
        return "unknown";
    }

    /**
     * 解压ZIP文件
     */
    private void extractZip(Path zipPath, Path extractDir) throws Exception {
        try (java.util.zip.ZipFile zipFile = new java.util.zip.ZipFile(zipPath.toFile())) {
            java.util.Enumeration<? extends java.util.zip.ZipEntry> entries = zipFile.entries();

            while (entries.hasMoreElements()) {
                java.util.zip.ZipEntry entry = entries.nextElement();
                Path entryPath = extractDir.resolve(entry.getName());

                if (entry.isDirectory()) {
                    Files.createDirectories(entryPath);
                } else {
                    if (entryPath.getParent() != null) {
                        Files.createDirectories(entryPath.getParent());
                    }
                    Files.copy(zipFile.getInputStream(entry), entryPath,
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    private void deleteDirectory(Path dir) throws Exception {
        Files.walk(dir)
            .sorted((a, b) -> b.compareTo(a))
            .forEach(p -> {
                try {
                    Files.delete(p);
                } catch (Exception ignored) {
                }
            });
    }

    private String getFileName(String path) {
        int lastSlash = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return lastSlash >= 0 ? path.substring(lastSlash + 1) : path;
    }

    private Object vectorToArray(float[] vector) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(vector[i]);
        }
        sb.append("]");
        return sb.toString();
    }
}
