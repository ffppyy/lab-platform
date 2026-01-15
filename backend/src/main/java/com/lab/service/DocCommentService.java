package com.lab.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.DocComment;
import com.lab.mapper.DocCommentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 文档评论服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocCommentService extends ServiceImpl<DocCommentMapper, DocComment> {

    /**
     * 获取文档的所有评论
     */
    public List<DocComment> getDocumentComments(Long documentId) {
        return baseMapper.getDocumentComments(documentId);
    }

    /**
     * 添加评论
     */
    public boolean addComment(Long documentId, Long userId, String content, Long parentId) {
        DocComment comment = new DocComment();
        comment.setDocumentId(documentId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setParentId(parentId != null ? parentId : 0L);
        return save(comment);
    }

    /**
     * 删除评论
     */
    public boolean deleteComment(Long commentId) {
        return removeById(commentId);
    }

    /**
     * 获取用户的文档评论列表（分页）
     */
    public Page<DocComment> getUserComments(Long userId, Integer pageNum, Integer pageSize) {
        // 计算偏移量
        int offset = (pageNum - 1) * pageSize;

        // 查询评论列表
        List<DocComment> comments = baseMapper.getUserComments(userId, offset, pageSize);

        // 查询总数
        int total = baseMapper.countByUserId(userId);

        // 构造分页结果
        Page<DocComment> page = new Page<>(pageNum, pageSize);
        page.setRecords(comments);
        page.setTotal(total);

        return page;
    }
}
