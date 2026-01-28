package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户资料扩展实体
 *
 * @author lab
 */
@Data
@TableName("user_profile")
@ApiModel(value = "用户资料扩展")
public class UserProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("所属团队ID")
    private Long groupId;

    @ApiModelProperty("年级")
    private String grade;

    @ApiModelProperty("研究方向")
    private String researchDirection;

    @ApiModelProperty("头像URL")
    private String avatar;

    @ApiModelProperty("个人简介")
    private String bio;

    @ApiModelProperty("个人语录")
    private String motto;

    @ApiModelProperty("技能标签（JSON数组）")
    private String skills;

    @ApiModelProperty("活跃度分数")
    private Integer activityScore;

    @ApiModelProperty("入学日期")
    private LocalDate entryDate;

    @ApiModelProperty("预计毕业日期")
    private LocalDate graduationDate;

    @ApiModelProperty("生日")
    private LocalDate birthday;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;

    // ========== 以下字段不在数据库中，仅用于展示 ==========

    @TableField(exist = false)
    @ApiModelProperty("用户名（关联user表）")
    private String username;

    @TableField(exist = false)
    @ApiModelProperty("昵称（关联user表）")
    private String nickname;

    @TableField(exist = false)
    @ApiModelProperty("真实姓名（关联user表）")
    private String realName;

    @TableField(exist = false)
    @ApiModelProperty("邮箱（关联user表）")
    private String email;

    @TableField(exist = false)
    @ApiModelProperty("手机号（关联user表）")
    private String phone;

    @TableField(exist = false)
    @ApiModelProperty("团队名称（关联mentor_group表）")
    private String groupName;

    @TableField(exist = false)
    @ApiModelProperty("导师ID（关联mentor_group表）")
    private Long mentorId;
}
