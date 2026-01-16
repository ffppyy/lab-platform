package com.lab.service;

/**
 * 活跃度服务接口
 *
 * @author lab
 */
public interface ActivityScoreService {

    /**
     * 计算并更新指定用户的活跃度
     * 活跃度计算公式：
     * - 发表动态：+10分/篇
     * - 收到评论：+5分/条
     * - 发表评论：+3分/条
     * - 收到点赞：+2分/个
     * - 发表点赞：+1分/个
     *
     * @param userId 用户ID
     */
    void calculateAndUpdateActivityScore(Long userId);

    /**
     * 批量计算并更新所有用户的活跃度
     */
    void calculateAllUsersActivityScore();
}
