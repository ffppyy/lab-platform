package com.lab.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lab.entity.AnonymousPost;
import com.lab.entity.PostVoteRecord;
import com.lab.mapper.AnonymousPostMapper;
import com.lab.mapper.PostVoteRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 匿名帖子服务
 *
 * @author lab
 */
@Service
@RequiredArgsConstructor
public class AnonymousPostService extends ServiceImpl<AnonymousPostMapper, AnonymousPost> {

    private final PostVoteRecordMapper voteRecordMapper;

    /**
     * 分页查询可见帖子
     */
    public IPage<AnonymousPost> getVisiblePosts(String keyword, String type, String sortBy, Integer pageNum, Integer pageSize) {
        Page<AnonymousPost> page = new Page<>(pageNum, pageSize);

        // 排序方式
        boolean isTimeSort = "time".equals(sortBy);

        // 构建查询条件
        LambdaQueryWrapper<AnonymousPost> queryWrapper = new LambdaQueryWrapper<AnonymousPost>()
                .eq(AnonymousPost::getStatus, "visible")
                .eq(type != null && !type.isEmpty(), AnonymousPost::getType, type);

        // 如果有关键词，添加搜索条件
        if (keyword != null && !keyword.trim().isEmpty()) {
            queryWrapper.like(AnonymousPost::getContent, keyword.trim());
        }

        queryWrapper.orderBy(isTimeSort, false, AnonymousPost::getCreatedAt)
                .orderBy(!isTimeSort, false, AnonymousPost::getUpvoteCount);

        return page(page, queryWrapper);
    }

    /**
     * 投票（旧版本，保留兼容）
     */
    public boolean vote(Long postId, Integer voteType) {
        AnonymousPost post = getById(postId);
        if (post == null) {
            return false;
        }

        if (voteType == 1) {
            post.setUpvoteCount(post.getUpvoteCount() + 1);
        } else {
            post.setDownvoteCount(post.getDownvoteCount() + 1);
        }

        return updateById(post);
    }

    /**
     * 投票（支持更改投票）
     * @param postId 帖子ID
     * @param voteType 投票类型：1-赞同 2-反对
     * @param fingerprint 用户指纹
     * @return 投票结果：success-成功, cancelled-取消投票, changed-更改投票
     */
    public Map<String, Object> voteWithRecord(Long postId, Integer voteType, String fingerprint) {
        AnonymousPost post = getById(postId);
        if (post == null) {
            throw new RuntimeException("帖子不存在");
        }

        // 查询是否已投票
        PostVoteRecord existingRecord = voteRecordMapper.findByPostIdAndFingerprint(postId, fingerprint);
        String result;
        String message;

        if (existingRecord == null) {
            // 首次投票
            PostVoteRecord newRecord = new PostVoteRecord();
            newRecord.setPostId(postId);
            newRecord.setFingerprint(fingerprint);
            newRecord.setVoteType(voteType);
            newRecord.setCreatedAt(LocalDateTime.now());
            voteRecordMapper.insert(newRecord);

            // 更新计数
            if (voteType == 1) {
                baseMapper.updateUpvoteCount(postId, 1);
            } else {
                baseMapper.updateDownvoteCount(postId, 1);
            }
            result = "success";
            message = "投票成功";

        } else if (existingRecord.getVoteType().equals(voteType)) {
            // 再次投相同票 = 取消投票
            voteRecordMapper.deleteById(existingRecord.getId());

            // 减少计数
            if (voteType == 1) {
                baseMapper.updateUpvoteCount(postId, -1);
            } else {
                baseMapper.updateDownvoteCount(postId, -1);
            }
            result = "cancelled";
            message = "已取消投票";

        } else {
            // 投相反票 = 更改投票
            Integer oldType = existingRecord.getVoteType();
            existingRecord.setVoteType(voteType);
            existingRecord.setUpdatedAt(LocalDateTime.now());
            voteRecordMapper.updateById(existingRecord);

            // 调整计数：旧类型-1，新类型+1
            if (oldType == 1) {
                baseMapper.updateUpvoteCount(postId, -1);
            } else {
                baseMapper.updateDownvoteCount(postId, -1);
            }
            if (voteType == 1) {
                baseMapper.updateUpvoteCount(postId, 1);
            } else {
                baseMapper.updateDownvoteCount(postId, 1);
            }
            result = "changed";
            message = "已更改投票";
        }

        // 返回结果和更新后的计数
        Map<String, Object> data = new HashMap<>();
        data.put("result", result);
        data.put("message", message);
        data.put("upvoteCount", post.getUpvoteCount() + (result.equals("cancelled") || (result.equals("changed") && voteType == 2) ? -1 : 0)
                + (result.equals("success") && voteType == 1 ? 1 : 0)
                + (result.equals("changed") && voteType == 1 ? 1 : 0));
        data.put("downvoteCount", post.getDownvoteCount() + (result.equals("cancelled") || (result.equals("changed") && voteType == 1) ? -1 : 0)
                + (result.equals("success") && voteType == 2 ? 1 : 0)
                + (result.equals("changed") && voteType == 2 ? 1 : 0));
        data.put("voteType", result.equals("cancelled") ? null : voteType);

        return data;
    }

    /**
     * 获取用户对帖子的投票状态
     */
    public Integer getUserVoteType(Long postId, String fingerprint) {
        PostVoteRecord record = voteRecordMapper.findByPostIdAndFingerprint(postId, fingerprint);
        return record != null ? record.getVoteType() : null;
    }

    /**
     * 批量获取用户对帖子的投票状态
     */
    public Map<Long, Integer> batchGetUserVoteType(Long[] postIds, String fingerprint) {
        Map<Long, Integer> result = new HashMap<>();
        for (Long postId : postIds) {
            Integer voteType = getUserVoteType(postId, fingerprint);
            if (voteType != null) {
                result.put(postId, voteType);
            }
        }
        return result;
    }

    /**
     * 举报
     */
    public boolean report(Long postId) {
        AnonymousPost post = getById(postId);
        if (post == null) {
            return false;
        }

        post.setReportCount(post.getReportCount() + 1);

        // 超过5次举报自动隐藏
        if (post.getReportCount() >= 5) {
            post.setStatus("hidden");
        }

        return updateById(post);
    }

    /**
     * 增加评论数
     */
    public void incrementCommentCount(Long postId) {
        AnonymousPost post = getById(postId);
        if (post != null) {
            post.setCommentCount(post.getCommentCount() + 1);
            updateById(post);
        }
    }

    /**
     * 减少评论数
     */
    public void decrementCommentCount(Long postId) {
        AnonymousPost post = getById(postId);
        if (post != null && post.getCommentCount() > 0) {
            post.setCommentCount(post.getCommentCount() - 1);
            updateById(post);
        }
    }
}
