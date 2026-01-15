package com.lab.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.Document;
import com.lab.entity.DocumentVote;
import com.lab.mapper.DocumentVoteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 文档投票服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class DocumentVoteService extends ServiceImpl<DocumentVoteMapper, DocumentVote> {

    private final DocumentService documentService;

    /**
     * 获取用户对文档的投票
     */
    public DocumentVote getUserVote(Long documentId, Long userId) {
        return baseMapper.getUserVote(documentId, userId);
    }

    /**
     * 投票（点赞或点踩）
     */
    @Transactional
    public boolean vote(Long documentId, Long userId, String voteType) {
        // 查找用户是否已经投过票
        DocumentVote existingVote = baseMapper.getUserVote(documentId, userId);
        Document document = documentService.getById(documentId);

        if (document == null) {
            return false;
        }

        if (existingVote != null) {
            // 如果投的是同样的票，则取消投票
            if (existingVote.getVoteType().equals(voteType)) {
                removeById(existingVote.getId());

                // 更新文档计数
                if ("up".equals(voteType)) {
                    document.setLikeCount(Math.max(0, document.getLikeCount() - 1));
                } else {
                    document.setDislikeCount(Math.max(0, document.getDislikeCount() - 1));
                }
            } else {
                // 如果投的是不同的票，更新投票类型
                existingVote.setVoteType(voteType);
                updateById(existingVote);

                // 更新文档计数（减去旧的，加上新的）
                if ("up".equals(voteType)) {
                    document.setLikeCount(document.getLikeCount() + 1);
                    document.setDislikeCount(Math.max(0, document.getDislikeCount() - 1));
                } else {
                    document.setDislikeCount(document.getDislikeCount() + 1);
                    document.setLikeCount(Math.max(0, document.getLikeCount() - 1));
                }
            }
        } else {
            // 没有投过票，创建新投票
            DocumentVote vote = new DocumentVote();
            vote.setDocumentId(documentId);
            vote.setUserId(userId);
            vote.setVoteType(voteType);
            save(vote);

            // 更新文档计数
            if ("up".equals(voteType)) {
                document.setLikeCount(document.getLikeCount() + 1);
            } else {
                document.setDislikeCount(document.getDislikeCount() + 1);
            }
        }

        return documentService.updateById(document);
    }

    /**
     * 取消投票
     */
    @Transactional
    public boolean cancelVote(Long documentId, Long userId) {
        DocumentVote vote = baseMapper.getUserVote(documentId, userId);
        if (vote == null) {
            return false;
        }

        Document document = documentService.getById(documentId);
        if (document == null) {
            return false;
        }

        // 更新文档计数
        if ("up".equals(vote.getVoteType())) {
            document.setLikeCount(Math.max(0, document.getLikeCount() - 1));
        } else {
            document.setDislikeCount(Math.max(0, document.getDislikeCount() - 1));
        }

        removeById(vote.getId());
        return documentService.updateById(document);
    }
}
