package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Document;
import com.lab.entity.DocumentVersion;
import com.lab.entity.User;
import com.lab.mapper.DocumentVersionMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文档版本服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocumentVersionService extends ServiceImpl<DocumentVersionMapper, DocumentVersion> {

    private final UserService userService;

    /**
     * 获取文档的所有版本（包含编辑人姓名和修改摘要）
     */
    public List<DocumentVersion> getDocumentVersions(Long documentId) {
        LambdaQueryWrapper<DocumentVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentVersion::getDocumentId, documentId)
                .orderByDesc(DocumentVersion::getVersionNumber);
        List<DocumentVersion> versions = list(wrapper);

        // 填充编辑人姓名
        if (!versions.isEmpty()) {
            // 获取所有编辑人ID
            List<Long> userIds = versions.stream()
                    .map(DocumentVersion::getCreatedBy)
                    .filter(id -> id != null)
                    .distinct()
                    .collect(Collectors.toList());

            if (!userIds.isEmpty()) {
                // 批量查询用户信息
                List<User> users = userService.listByIds(userIds);
                Map<Long, String> userMap = users.stream()
                        .collect(Collectors.toMap(User::getId, User::getRealName));

                // 填充姓名
                versions.forEach(version -> {
                    if (version.getCreatedBy() != null) {
                        String name = userMap.get(version.getCreatedBy());
                        version.setCreatorName(name != null ? name : "未知用户");
                    }
                });
            }

            // 计算修改摘要（与前一版本的差异）
            for (int i = 0; i < versions.size(); i++) {
                DocumentVersion currentVersion = versions.get(i);
                if (i < versions.size() - 1) {
                    DocumentVersion previousVersion = versions.get(i + 1);
                    String diff = calculateDiff(previousVersion.getContent(), currentVersion.getContent());
                    currentVersion.setDiffSummary(diff);
                } else {
                    // 第一个版本（最旧的版本）没有前一版本
                    currentVersion.setDiffSummary("初始版本");
                }
            }
        }

        return versions;
    }

    /**
     * 计算两个文本之间的差异（简单的字符级别对比）
     */
    private String calculateDiff(String oldContent, String newContent) {
        if (oldContent == null) oldContent = "";
        if (newContent == null) newContent = "";

        // 计算文本长度变化
        int oldLength = oldContent.length();
        int newLength = newContent.length();
        int lengthDiff = newLength - oldLength;

        StringBuilder summary = new StringBuilder();

        if (oldLength == 0 && newLength > 0) {
            summary.append("新增文档（").append(newLength).append(" 字符）");
        } else if (newLength == 0) {
            summary.append("清空文档");
        } else {
            // 计算变化比例
            double changeRatio = Math.abs(lengthDiff) * 100.0 / oldLength;

            if (lengthDiff > 0) {
                summary.append("增加 ").append(lengthDiff).append(" 字符");
                if (changeRatio > 50) {
                    summary.append("（大幅新增）");
                } else if (changeRatio > 10) {
                    summary.append("（部分新增）");
                }
            } else if (lengthDiff < 0) {
                summary.append("删除 ").append(Math.abs(lengthDiff)).append(" 字符");
                if (changeRatio > 50) {
                    summary.append("（大幅删减）");
                } else if (changeRatio > 10) {
                    summary.append("（部分删减）");
                }
            } else {
                summary.append("内容修订（字符数不变）");
            }

            // 尝试查找具体的标题变化（如果有）
            String oldTitle = extractFirstHeading(oldContent);
            String newTitle = extractFirstHeading(newContent);
            if (!oldTitle.equals(newTitle) && !oldTitle.isEmpty() && !newTitle.isEmpty()) {
                summary.append("，标题从「").append(oldTitle).append("」改为「").append(newTitle).append("」");
            }
        }

        return summary.toString();
    }

    /**
     * 提取 markdown 中的第一个标题
     */
    private String extractFirstHeading(String content) {
        if (content == null || content.isEmpty()) {
            return "";
        }
        String[] lines = content.split("\n");
        for (String line : lines) {
            line = line.trim();
            if (line.startsWith("# ")) {
                return line.substring(2).trim();
            } else if (line.startsWith("## ")) {
                return line.substring(3).trim();
            } else if (line.startsWith("### ")) {
                return line.substring(4).trim();
            }
        }
        return "";
    }

    /**
     * 创建新版本
     */
    @Transactional
    public DocumentVersion createVersion(Document document, Long userId, String changeLog) {
        // 获取当前最大版本号
        LambdaQueryWrapper<DocumentVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentVersion::getDocumentId, document.getId())
                .orderByDesc(DocumentVersion::getVersionNumber)
                .last("LIMIT 1");
        DocumentVersion lastVersion = getOne(wrapper);

        Integer nextVersion = (lastVersion != null ? lastVersion.getVersionNumber() : 0) + 1;

        DocumentVersion version = new DocumentVersion();
        version.setDocumentId(document.getId());
        version.setVersionNumber(nextVersion);
        version.setContent(document.getContent());
        version.setChangeLog(changeLog);
        version.setCreatedBy(userId);
        version.setCreatedAt(java.time.LocalDateTime.now());

        save(version);
        return version;
    }

    /**
     * 获取指定版本
     */
    public DocumentVersion getVersion(Long documentId, Integer versionNumber) {
        LambdaQueryWrapper<DocumentVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentVersion::getDocumentId, documentId)
                .eq(DocumentVersion::getVersionNumber, versionNumber);
        return getOne(wrapper);
    }
}
