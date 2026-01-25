package com.lab.controller;

import com.lab.common.Result;
import com.lab.mapper.*;
import com.lab.service.*;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 统计控制器
 *
 * @author lab
 */
@Api(tags = "数据统计", description = "平台数据统计")
@RestController
@RequestMapping("/stats")
@RequiredArgsConstructor
@CrossOrigin
public class StatsController {

    private final UserService userService;
    private final MomentService momentService;
    private final DocumentMapper documentMapper;
    private final PublicationMapper publicationMapper;
    private final MilestoneService milestoneService;
    private final PhotoService photoService;

    @org.springframework.beans.factory.annotation.Value("${lab.site.start-date:2018-01-16}")
    private String siteStartDate;

    /**
     * 获取站点配置信息
     */
    @ApiOperation(value = "获取站点配置")
    @GetMapping("/site-config")
    public Result<Map<String, Object>> getSiteConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put("startDate", siteStartDate);
        return Result.success(config);
    }

    /**
     * 获取平台总览统计
     */
    @ApiOperation(value = "获取平台总览统计")
    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverview() {
        Map<String, Object> stats = new HashMap<>();

        // 站点建站日期
        stats.put("siteStartDate", siteStartDate);

        // 论文统计
        stats.put("publicationCount", publicationMapper.selectCount(null));

        // 用户统计
        stats.put("userCount", userService.count());

        // 获奖统计（里程碑中的award类型）
        List<Map<String, Object>> milestoneStats = milestoneService.getCategoryStats();
        int awardCount = 0;
        for (Map<String, Object> item : milestoneStats) {
            if ("award".equals(item.get("category"))) {
                awardCount = ((Number) item.get("count")).intValue();
                break;
            }
        }
        stats.put("awardCount", awardCount);

        // 项目统计（里程碑中的project类型）
        int projectCount = 0;
        for (Map<String, Object> item : milestoneStats) {
            if ("project".equals(item.get("category"))) {
                projectCount = ((Number) item.get("count")).intValue();
                break;
            }
        }
        stats.put("projectCount", projectCount);

        // 文档统计
        stats.put("documentCount", documentMapper.selectCount(null));

        // 动态统计
        stats.put("momentCount", momentService.count());

        // 照片统计
        stats.put("photoCount", photoService.countTotal());

        // 里程碑统计
        stats.put("milestoneCount", milestoneService.countTotal());

        return Result.success(stats);
    }

    /**
     * 获取论文年度统计
     */
    @ApiOperation(value = "获取论文年度统计")
    @GetMapping("/publications/yearly")
    public Result<List<Map<String, Object>>> getPublicationYearlyStats() {
        // 获取最近6年的论文统计
        int currentYear = LocalDate.now().getYear();
        List<Map<String, Object>> yearlyStats = new ArrayList<>();

        for (int year = currentYear - 5; year <= currentYear; year++) {
            Map<String, Object> item = new HashMap<>();
            item.put("year", year);

            // 查询该年论文数量（根据publication_date的年份）
            LocalDate startOfYear = LocalDate.of(year, 1, 1);
            LocalDate endOfYear = LocalDate.of(year, 12, 31);

            long journalCount = publicationMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.lab.entity.Publication>()
                    .ge("publication_date", startOfYear)
                    .le("publication_date", endOfYear)
                    .eq("type", "journal")
            );
            long conferenceCount = publicationMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.lab.entity.Publication>()
                    .ge("publication_date", startOfYear)
                    .le("publication_date", endOfYear)
                    .eq("type", "conference")
            );

            item.put("journal", journalCount);
            item.put("conference", conferenceCount);
            item.put("total", journalCount + conferenceCount);

            yearlyStats.add(item);
        }

        return Result.success(yearlyStats);
    }

    /**
     * 获取成员构成统计
     */
    @ApiOperation(value = "获取成员构成统计")
    @GetMapping("/members/composition")
    public Result<List<Map<String, Object>>> getMemberComposition() {
        // 根据用户类型统计
        List<Map<String, Object>> composition = new ArrayList<>();

        // 硕士研究生
        Map<String, Object> master = new HashMap<>();
        master.put("name", "硕士研究生");
        master.put("value", userService.countByType("master"));
        composition.add(master);

        // 博士研究生
        Map<String, Object> phd = new HashMap<>();
        phd.put("name", "博士研究生");
        phd.put("value", userService.countByType("phd"));
        composition.add(phd);

        // 教师
        Map<String, Object> teacher = new HashMap<>();
        teacher.put("name", "教师");
        teacher.put("value", userService.countByType("teacher"));
        composition.add(teacher);

        // 博士后
        Map<String, Object> postdoc = new HashMap<>();
        postdoc.put("name", "博士后");
        postdoc.put("value", userService.countByType("postdoc"));
        composition.add(postdoc);

        return Result.success(composition);
    }

    /**
     * 获取研究方向分布
     */
    @ApiOperation(value = "获取研究方向分布")
    @GetMapping("/research/directions")
    public Result<Map<String, Object>> getResearchDirections() {
        // 统计论文关键词分布
        Map<String, Object> directions = new HashMap<>();

        // 这里可以根据论文的关键词进行统计
        // 暂时返回模拟数据
        List<String> indicators = Arrays.asList(
            "计算机视觉", "自然语言处理", "机器学习",
            "数据挖掘", "知识图谱", "多模态学习"
        );
        List<Integer> values = Arrays.asList(42, 35, 38, 28, 22, 30);

        directions.put("indicators", indicators);
        directions.put("values", values);

        return Result.success(directions);
    }

    /**
     * 获取平台活跃度趋势
     */
    @ApiOperation(value = "获取平台活跃度趋势")
    @GetMapping("/activity/trend")
    public Result<Map<String, Object>> getActivityTrend() {
        Map<String, Object> trend = new HashMap<>();

        List<String> months = Arrays.asList(
            "1月", "2月", "3月", "4月", "5月", "6月",
            "7月", "8月", "9月", "10月", "11月", "12月"
        );
        trend.put("months", months);

        // 文档阅读趋势（模拟数据，实际应该从DocumentRead表统计）
        trend.put("documentReads", Arrays.asList(120, 132, 101, 134, 90, 230, 210, 182, 191, 234, 290, 330));

        // 动态发布趋势
        trend.put("momentPosts", Arrays.asList(30, 45, 52, 48, 60, 72, 85, 78, 92, 88, 105, 120));

        // 知识库贡献趋势
        trend.put("docContributions", Arrays.asList(15, 22, 18, 28, 35, 42, 38, 45, 52, 48, 55, 62));

        return Result.success(trend);
    }

    /**
     * 获取最近活动
     */
    @ApiOperation(value = "获取最近活动")
    @GetMapping("/recent-activities")
    public Result<List<Map<String, Object>>> getRecentActivities() {
        List<Map<String, Object>> activities = new ArrayList<>();

        // 获取最近的动态、文档、论文等活动
        // 这里简化处理，实际应该从各个表查询最近的记录

        // 示例活动
        Map<String, Object> activity1 = new HashMap<>();
        activity1.put("type", "moment");
        activity1.put("title", "新动态发布");
        activity1.put("time", "刚刚");
        activity1.put("icon", "📝");
        activities.add(activity1);

        Map<String, Object> activity2 = new HashMap<>();
        activity2.put("type", "document");
        activity2.put("title", "知识库新增文档");
        activity2.put("time", "1小时前");
        activity2.put("icon", "📚");
        activities.add(activity2);

        return Result.success(activities);
    }
}
