package com.lab.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lab.common.PageResult;
import com.lab.common.Result;
import com.lab.dto.UserPublicationDTO;
import com.lab.dto.PublicationClaimDTO;
import com.lab.entity.User;
import com.lab.entity.UserProfile;
import com.lab.service.UserService;
import com.lab.entity.Publication;
import com.lab.entity.UserPublication;
import com.lab.service.PublicationService;
import com.lab.service.DoiService;
import com.lab.service.UserPublicationService;
import com.lab.service.TopVenueService;
import com.lab.service.UserProfileService;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

/**
 * 论文/成果控制器
 *
 * @author lab
 */
@Slf4j
@Api(tags = "论文成果", description = "论文和成果展示")
@RestController
@RequestMapping("/publication")
@RequiredArgsConstructor
@CrossOrigin
public class PublicationController {

    private final PublicationService publicationService;
    private final DoiService doiService;
    private final UserPublicationService userPublicationService;
    private final TopVenueService topVenueService;
    private final UserProfileService userProfileService;
    private final UserService userService;

    /**
     * 获取论文列表
     */
    @ApiOperation(value = "获取论文列表")
    @GetMapping("/list")
    public Result<PageResult<Publication>> getPublications(
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer page,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "12") Integer size,
            @ApiParam(value = "年份") @RequestParam(required = false) Integer year,
            @ApiParam(value = "类型") @RequestParam(required = false) String type,
            @ApiParam(value = "关键词") @RequestParam(required = false) String keyword) {

        System.out.println("=== 论文查询参数 === page=" + page + ", size=" + size + ", year=" + year + ", type=" + type + ", keyword=" + keyword);
        log.info("查询论文列表: page={}, size={}, year={}, type={}, keyword={}", page, size, year, type, keyword);
        IPage<Publication> result = publicationService.getPublicationPage(page, size, year, type, keyword);
        System.out.println("=== 论文查询结果 === total=" + result.getTotal() + ", records=" + result.getRecords().size());
        log.info("查询结果: total={}, records={}", result.getTotal(), result.getRecords().size());
        return Result.success(PageResult.of(
                result.getCurrent(),
                result.getSize(),
                result.getTotal(),
                result.getRecords()
        ));
    }

    /**
     * 获取论文详情
     */
    @ApiOperation(value = "获取论文详情")
    @GetMapping("/{id}")
    public Result<Publication> getPublication(@PathVariable Long id) {
        Publication pub = publicationService.getById(id);
        return pub != null ? Result.success(pub) : Result.notFound("论文不存在");
    }

    /**
     * 添加论文
     */
    @ApiOperation(value = "添加论文")
    @PostMapping
    public Result<String> addPublication(@RequestBody Publication publication) {
        // DOI去重检查
        if (publication.getDoi() != null && !publication.getDoi().trim().isEmpty()) {
            Publication existingPub = publicationService.getByDoi(publication.getDoi().trim());
            if (existingPub != null) {
                return Result.error("该DOI已存在，请勿重复添加");
            }
        }

        boolean success = publicationService.save(publication);
        return success ? Result.success("添加成功") : Result.error("添加失败");
    }

    /**
     * 更新论文
     */
    @ApiOperation(value = "更新论文")
    @PutMapping("/{id}")
    public Result<String> updatePublication(@PathVariable Long id, @RequestBody Publication publication) {
        publication.setId(id);
        boolean success = publicationService.updateById(publication);
        return success ? Result.success("更新成功") : Result.error("更新失败");
    }

    /**
     * 删除论文
     */
    @ApiOperation(value = "删除论文")
    @DeleteMapping("/{id}")
    public Result<String> deletePublication(@PathVariable Long id) {
        boolean success = publicationService.removeById(id);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    /**
     * 获取用户论文
     */
    @ApiOperation(value = "获取用户论文")
    @GetMapping("/user/{userId}")
    public Result<PageResult<UserPublicationDTO>> getUserPublications(
            @PathVariable Long userId,
            @ApiParam(value = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @ApiParam(value = "页大小") @RequestParam(defaultValue = "10") Integer pageSize) {

        IPage<UserPublicationDTO> page = publicationService.getUserPublications(userId, pageNum, pageSize);
        return Result.success(PageResult.of(
                page.getCurrent(),
                page.getSize(),
                page.getTotal(),
                page.getRecords()
        ));
    }

    /**
     * 根据DOI自动填充论文信息
     */
    @ApiOperation(value = "根据DOI自动填充论文信息")
    @PostMapping("/fetch-doi")
    public Result<Map<String, Object>> fetchByDoi(@RequestBody Map<String, String> request) {
        String doi = request.get("doi");
        if (doi == null || doi.trim().isEmpty()) {
            return Result.error("DOI不能为空");
        }

        try {
            Map<String, Object> data = doiService.fetchByDoi(doi);
            return Result.success(data);
        } catch (Exception e) {
            return Result.error("解析失败: " + e.getMessage());
        }
    }

    /**
     * 将论文关联到用户
     */
    @ApiOperation(value = "将论文关联到用户")
    @PostMapping("/link-user")
    public Result<String> linkToUser(@RequestBody Map<String, Object> request) {
        Long publicationId = Long.valueOf(request.get("publicationId").toString());
        Long userId = Long.valueOf(request.get("userId").toString());
        Integer authorOrder = request.get("authorOrder") != null
            ? Integer.valueOf(request.get("authorOrder").toString())
            : 1;
        Boolean isFirstAuthor = Boolean.valueOf(request.get("isFirstAuthor") != null
            ? request.get("isFirstAuthor").toString()
            : "false");
        Boolean isCorrespondingAuthor = Boolean.valueOf(request.get("isCorrespondingAuthor") != null
            ? request.get("isCorrespondingAuthor").toString()
            : "false");
        String contributionType = request.get("contributionType") != null
            ? request.get("contributionType").toString()
            : "author";

        // 检查是否已经关联
        if (userPublicationService.isUserLinkedToPublication(userId, publicationId)) {
            return Result.error("该论文已关联到此用户");
        }

        UserPublication userPublication = new UserPublication();
        userPublication.setUserId(userId);
        userPublication.setPublicationId(publicationId);
        userPublication.setAuthorOrder(authorOrder);
        userPublication.setIsFirstAuthor(isFirstAuthor);
        userPublication.setIsCorrespondingAuthor(isCorrespondingAuthor);
        userPublication.setContributionType(contributionType);

        boolean success = userPublicationService.save(userPublication);
        return success ? Result.success("关联成功") : Result.error("关联失败");
    }

    /**
     * 取消用户与论文的关联
     */
    @ApiOperation(value = "取消用户与论文的关联")
    @DeleteMapping("/unlink-user/{publicationId}/{userId}")
    public Result<String> unlinkFromUser(
            @PathVariable Long publicationId,
            @PathVariable Long userId) {

        boolean success = userPublicationService.lambdaUpdate()
                .eq(com.lab.entity.UserPublication::getUserId, userId)
                .eq(com.lab.entity.UserPublication::getPublicationId, publicationId)
                .remove();

        return success ? Result.success("取消关联成功") : Result.error("取消关联失败");
    }

    /**
     * 获取用户的成果统计
     */
    @ApiOperation(value = "获取用户的成果统计")
    @GetMapping("/user-stats/{userId}")
    public Result<Map<String, Object>> getUserStats(@PathVariable Long userId) {
        Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("totalPapers", userPublicationService.getUserPublications(userId).size());
        stats.put("firstAuthorPapers", userPublicationService.countFirstAuthorPapers(userId));
        stats.put("correspondingAuthorPapers", userPublicationService.countCorrespondingAuthorPapers(userId));
        return Result.success(stats);
    }

    /**
     * 认领论文
     */
    @ApiOperation(value = "认领论文")
    @PostMapping("/{id}/claim")
    public Result<String> claimPublication(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {

        Long userId = Long.valueOf(request.get("userId").toString());
        Integer authorOrder = request.get("authorOrder") != null
            ? Integer.valueOf(request.get("authorOrder").toString())
            : 1;
        Boolean isFirstAuthor = Boolean.valueOf(request.get("isFirstAuthor") != null
            ? request.get("isFirstAuthor").toString()
            : "false");
        Boolean isCorrespondingAuthor = Boolean.valueOf(request.get("isCorrespondingAuthor") != null
            ? request.get("isCorrespondingAuthor").toString()
            : "false");
        String contributionType = request.get("contributionType") != null
            ? request.get("contributionType").toString()
            : "author";

        // 检查论文是否存在
        Publication publication = publicationService.getById(id);
        if (publication == null) {
            return Result.error("论文不存在");
        }

        // 检查是否已经认领
        if (userPublicationService.isUserLinkedToPublication(userId, id)) {
            return Result.error("你已经认领了这篇论文");
        }

        // 验证作者顺序（如果有作者信息）
        if (publication.getAuthors() != null && !publication.getAuthors().isEmpty()) {
            try {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                com.fasterxml.jackson.databind.JsonNode authors = mapper.readTree(publication.getAuthors());
                if (authors.isArray() && authorOrder > authors.size()) {
                    return Result.error("作者顺序超出论文作者数量");
                }
            } catch (Exception e) {
                // JSON解析失败，不验证作者顺序
            }
        }

        UserPublication userPublication = new UserPublication();
        userPublication.setUserId(userId);
        userPublication.setPublicationId(id);
        userPublication.setAuthorOrder(authorOrder);
        userPublication.setIsFirstAuthor(isFirstAuthor);
        userPublication.setIsCorrespondingAuthor(isCorrespondingAuthor);
        userPublication.setContributionType(contributionType);

        boolean success = userPublicationService.save(userPublication);
        if (!success) {
            return Result.error("认领失败");
        }

        // 计算并增加活跃度
        try {
            int activityPoints = calculateActivityPoints(publication, authorOrder, isCorrespondingAuthor);
            if (activityPoints > 0) {
                userProfileService.addActivityPoints(userId, activityPoints);
            }
        } catch (Exception e) {
            // 活跃度计算失败不影响认领成功
        }

        return Result.success("认领成功，活跃度+" + calculateActivityPoints(publication, authorOrder, isCorrespondingAuthor));
    }

    /**
     * 计算活跃度得分
     */
    private int calculateActivityPoints(Publication publication, Integer authorOrder, Boolean isCorrespondingAuthor) {
        String venue = publication.getVenue();

        // 判断是否是顶刊
        boolean isTop = topVenueService.isTopVenue(venue);

        int baseScore = isTop ? 100 : 50; // 顶刊基础分100，普通期刊50

        // 根据作者顺序和期刊级别计算系数
        double authorCoefficient = getAuthorCoefficient(authorOrder, isTop);

        // 计算基础得分
        int points = (int) (baseScore * authorCoefficient);

        // 如果是通讯作者，额外加分
        if (Boolean.TRUE.equals(isCorrespondingAuthor)) {
            points += isTop ? 50 : 25;
        }

        return points;
    }

    /**
     * 根据作者顺序和期刊级别获取系数
     * 顶刊的第1、第2作者获得更高系数
     */
    private double getAuthorCoefficient(Integer authorOrder, boolean isTop) {
        if (authorOrder == null) {
            return isTop ? 5.0 : 4.0; // 默认第一作者系数
        }

        if (isTop) {
            // 顶刊系数 - 第1、第2作者获得大量分数
            switch (authorOrder) {
                case 1:
                    return 5.0;  // 顶刊第1作者：100 × 5.0 = 500分
                case 2:
                    return 4.0;  // 顶刊第2作者：100 × 4.0 = 400分
                default:
                    return 2.0;  // 顶刊第3+作者：100 × 2.0 = 200分
            }
        } else {
            // 普通期刊系数
            switch (authorOrder) {
                case 1:
                    return 4.0;  // 普通第1作者：50 × 4.0 = 200分
                case 2:
                    return 0.8;  // 普通第2作者：50 × 0.8 = 40分
                case 3:
                    return 0.6;  // 普通第3作者：50 × 0.6 = 30分
                default:
                    return 0.4;  // 普通第4+作者：50 × 0.4 = 20分
            }
        }
    }

    /**
     * 取消认领论文
     */
    @ApiOperation(value = "取消认领论文")
    @DeleteMapping("/{id}/claim")
    public Result<String> cancelClaimPublication(
            @PathVariable Long id,
            @RequestParam Long userId) {

        // 检查是否已认领
        if (!userPublicationService.isUserLinkedToPublication(userId, id)) {
            return Result.error("你还没有认领这篇论文");
        }

        boolean success = userPublicationService.lambdaUpdate()
                .eq(UserPublication::getUserId, userId)
                .eq(UserPublication::getPublicationId, id)
                .remove();

        return success ? Result.success("取消认领成功") : Result.error("取消认领失败");
    }

    /**
     * 获取论文的认领情况
     */
    @ApiOperation(value = "获取论文的认领情况")
    @GetMapping("/{id}/claims")
    public Result<java.util.List<PublicationClaimDTO>> getPublicationClaims(@PathVariable Long id) {
        java.util.List<UserPublication> claims = userPublicationService.lambdaQuery()
                .eq(UserPublication::getPublicationId, id)
                .list();

        // 转换为DTO并添加用户信息
        java.util.List<PublicationClaimDTO> dtoList = new java.util.ArrayList<>();
        for (UserPublication claim : claims) {
            PublicationClaimDTO dto = new PublicationClaimDTO();
            dto.setId(claim.getId());
            dto.setPublicationId(claim.getPublicationId());
            dto.setUserId(claim.getUserId());
            dto.setAuthorOrder(claim.getAuthorOrder());
            dto.setIsCorresponding(claim.getIsCorrespondingAuthor());
            dto.setCreatedAt(claim.getCreatedAt());

            // 获取用户信息
            User user = userService.getById(claim.getUserId());
            if (user != null) {
                dto.setUserName(user.getNickname() != null ? user.getNickname() : user.getUsername());
            }

            // 获取用户头像
            UserProfile profile = userProfileService.lambdaQuery()
                    .eq(UserProfile::getUserId, claim.getUserId())
                    .one();
            if (profile != null) {
                dto.setUserAvatar(profile.getAvatar());
            }

            dtoList.add(dto);
        }

        return Result.success(dtoList);
    }

    /**
     * 检查用户是否已认领论文
     */
    @ApiOperation(value = "检查用户是否已认领论文")
    @GetMapping("/{id}/claim-status")
    public Result<Boolean> checkClaimStatus(
            @PathVariable Long id,
            @RequestParam Long userId) {

        boolean hasClaimed = userPublicationService.isUserLinkedToPublication(userId, id);
        return Result.success(hasClaimed);
    }

    /**
     * 获取团队的论文成果
     */
    @ApiOperation(value = "获取团队的论文成果")
    @GetMapping("/group/{groupId}")
    public Result<List<Publication>> getGroupPublications(@PathVariable Long groupId) {
        try {
            // 获取团队所有成员的论文
            List<Publication> publications = publicationService.getGroupPublications(groupId);
            return Result.success(publications);
        } catch (Exception e) {
            return Result.error("获取团队成果失败: " + e.getMessage());
        }
    }
}
