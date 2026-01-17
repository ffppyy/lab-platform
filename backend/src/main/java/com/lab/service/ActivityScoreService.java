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
     * - 发表文档：+15分/篇
     * - 认领论文：根据期刊级别、作者顺序、通讯作者身份计算（顶刊第1作者500分，普通第1作者200分等）
     * - 发表语录：+5分/条
     * - 收到评论：+5分/条
     * - 发表评论：+3分/条
     * - 收到点赞：+2分/个
     * - 发出点赞：+1分/个
     *
     * @param userId 用户ID
     */
    void calculateAndUpdateActivityScore(Long userId);

    /**
     * 批量计算并更新所有用户的活跃度
     */
    void calculateAllUsersActivityScore();
}
