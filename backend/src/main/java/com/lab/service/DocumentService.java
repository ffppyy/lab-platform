package com.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Document;
import com.lab.entity.DocumentVersion;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.mapper.DocumentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lab.dto.ChatMessageDTO;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文档服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocumentService extends ServiceImpl<DocumentMapper, Document> {

    private final DocumentVersionService documentVersionService;
    private final UserService userService;
    private final UserProfileService userProfileService;
    private final AiChatService aiChatService;

    /**
     * 分页查询文档
     */
    public IPage<Document> getDocumentPage(Long categoryId, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        IPage<Document> result = lambdaQuery()
                .eq(categoryId != null, Document::getCategoryId, categoryId)
                .eq(Document::getIsPublic, 1)
                .orderByDesc(Document::getIsTop)
                .orderByDesc(Document::getCreatedAt)
                .page(page);

        // 填充评论数量
        enrichCommentCount(result.getRecords());
        // 填充作者信息
        enrichAuthorInfo(result.getRecords());
        return result;
    }

    /**
     * 搜索文档
     */
    public IPage<Document> searchDocuments(String keyword, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        IPage<Document> result = baseMapper.searchDocuments(page, keyword);

        // 填充评论数量
        enrichCommentCount(result.getRecords());
        // 填充作者信息
        enrichAuthorInfo(result.getRecords());
        return result;
    }

    /**
     * 批量填充文档的评论数量
     */
    private void enrichCommentCount(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }

        // 收集所有文档ID
        List<Long> documentIds = documents.stream()
                .map(Document::getId)
                .collect(Collectors.toList());

        // 批量查询评论数量
        List<Map<String, Object>> commentCounts = getBaseMapper().getCommentCounts(documentIds);

        // 转换为 Map 方便查找
        Map<Long, Integer> countMap = commentCounts.stream()
                .collect(Collectors.toMap(
                        map -> ((Number) map.get("document_id")).longValue(),
                        map -> ((Number) map.get("comment_count")).intValue()
                ));

        // 填充评论数量
        documents.forEach(doc -> {
            Integer count = countMap.get(doc.getId());
            doc.setCommentCount(count != null ? count : 0);
        });
    }

    /**
     * 批量填充文档的作者信息（公开方法，供Controller调用）
     */
    public void enrichAuthorInfoPublic(List<Document> documents) {
        enrichAuthorInfo(documents);
    }

    /**
     * 批量填充文档的作者信息
     */
    private void enrichAuthorInfo(List<Document> documents) {
        if (documents == null || documents.isEmpty()) {
            return;
        }

        // 收集所有作者ID
        List<Long> authorIds = documents.stream()
                .map(Document::getAuthorId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());

        if (authorIds.isEmpty()) {
            return;
        }

        // 批量查询用户信息
        List<User> users = userService.listByIds(authorIds);
        Map<Long, User> userMap = users.stream()
                .collect(Collectors.toMap(User::getId, u -> u));

        // 批量查询用户资料（注意：UserProfile 的主键是 id，不是 userId，所以不能用 listByIds）
        List<UserProfile> profiles = userProfileService.lambdaQuery()
                .in(UserProfile::getUserId, authorIds)
                .list();
        Map<Long, UserProfile> profileMap = profiles.stream()
                .collect(Collectors.toMap(UserProfile::getUserId, p -> p));

        // 填充作者信息
        documents.forEach(doc -> {
            if (doc.getAuthorId() != null) {
                User user = userMap.get(doc.getAuthorId());
                if (user != null) {
                    doc.setAuthorUsername(user.getUsername());
                    doc.setAuthorNickname(user.getNickname());
                    doc.setAuthorRealName(user.getRealName());
                }

                UserProfile profile = profileMap.get(doc.getAuthorId());
                if (profile != null) {
                    doc.setAuthorAvatar(profile.getAvatar());
                }
            }
        });
    }

    /**
     * 获取文档详情（带作者信息）
     */
    @Override
    public Document getById(Serializable id) {
        Document doc = baseMapper.selectById(id);
        if (doc != null) {
            // 填充作者信息
            List<Document> docs = new java.util.ArrayList<>();
            docs.add(doc);
            enrichAuthorInfo(docs);
        }
        return doc;
    }

    /**
     * 增加浏览次数
     */
    public void incrementViewCount(Long id) {
        Document doc = getById(id);
        if (doc != null) {
            doc.setViewCount(doc.getViewCount() + 1);
            updateById(doc);
        }
    }

    /**
     * 更新文档（带版本控制）
     */
    @Transactional
    public boolean updateDocumentWithVersion(Document document, Long userId, String changeLog) {
        // 使用baseMapper直接查询，避免enrichAuthorInfo的额外查询开销
        Document existingDoc = baseMapper.selectById(document.getId());
        if (existingDoc != null) {
            // 检查内容是否有实际变化
            boolean hasContentChanged = hasDocumentChanged(existingDoc, document);

            if (hasContentChanged) {
                // 只有内容有变化时才保存版本
                documentVersionService.createVersion(existingDoc, userId, changeLog);
            }
        }

        // 更新文档
        return updateById(document);
    }

    /**
     * 检查文档是否有实质性变化
     */
    private boolean hasDocumentChanged(Document oldDoc, Document newDoc) {
        // 比较标题
        if (!java.util.Objects.equals(oldDoc.getTitle(), newDoc.getTitle())) {
            return true;
        }

        // 比较内容
        String oldContent = oldDoc.getContent() == null ? "" : oldDoc.getContent();
        String newContent = newDoc.getContent() == null ? "" : newDoc.getContent();
        if (!java.util.Objects.equals(oldContent, newContent)) {
            return true;
        }

        // 比较分类
        if (!java.util.Objects.equals(oldDoc.getCategoryId(), newDoc.getCategoryId())) {
            return true;
        }

        // 比较可见性
        if (!java.util.Objects.equals(oldDoc.getIsPublic(), newDoc.getIsPublic())) {
            return true;
        }

        // 比较置顶状态
        if (!java.util.Objects.equals(oldDoc.getIsTop(), newDoc.getIsTop())) {
            return true;
        }

        // 所有关键字段都没有变化
        return false;
    }

    /**
     * 获取用户创建的文档列表
     */
    public IPage<Document> getUserDocuments(Long userId, Integer pageNum, Integer pageSize) {
        Page<Document> page = new Page<>(pageNum, pageSize);
        IPage<Document> result = lambdaQuery()
                .eq(Document::getAuthorId, userId)
                .orderByDesc(Document::getCreatedAt)
                .page(page);

        // 填充评论数量
        enrichCommentCount(result.getRecords());
        // 填充作者信息
        enrichAuthorInfo(result.getRecords());
        return result;
    }

    /**
     * 使用AI生成文档摘要
     */
    public String generateSummary(Long documentId) {
        Document doc = getById(documentId);
        if (doc == null) {
            return null;
        }

        // 截取内容（避免太长）
        String content = doc.getContent();
        if (content == null || content.trim().isEmpty()) {
            return null;
        }

        // 限制内容长度（约2000字）
        if (content.length() > 2000) {
            content = content.substring(0, 2000) + "...";
        }

        // 构建AI请求
        List<ChatMessageDTO> messages = new ArrayList<>();

        ChatMessageDTO systemMsg = new ChatMessageDTO();
        systemMsg.setRole("system");
        systemMsg.setContent("你是一个专业的文档摘要助手。请用简洁的中文为给定的文章生成一段摘要，字数严格控制在50-100字之间。要求：1.用一段连贯的话概括，不要分点列举；2.直接输出摘要内容，不需要任何前缀或说明。");
        messages.add(systemMsg);

        ChatMessageDTO userMsg = new ChatMessageDTO();
        userMsg.setRole("user");
        userMsg.setContent("请为以下文章生成摘要：\n\n标题：" + doc.getTitle() + "\n\n内容：\n" + content);
        messages.add(userMsg);

        // 调用AI服务（非流式）
        String summary = aiChatService.chat(messages);

        // 保存摘要到数据库
        if (summary != null && !summary.trim().isEmpty() && !summary.contains("抱歉") && !summary.contains("服务异常")) {
            doc.setSummary(summary.trim());
            updateById(doc);
            return summary.trim();
        }

        return null;
    }
}
