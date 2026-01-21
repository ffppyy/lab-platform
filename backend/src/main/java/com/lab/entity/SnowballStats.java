package com.lab.entity;

import com.baomidou.mybatisplus.annotation.*;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 打雪仗游戏统计实体
 *
 * @author lab
 */
@Data
@TableName("`snowball_stats`")
@ApiModel(value = "打雪仗游戏统计")
public class SnowballStats implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("用户ID")
    private Long userId;

    @ApiModelProperty("总场次")
    private Integer totalGames;

    @ApiModelProperty("胜场")
    private Integer wins;

    @ApiModelProperty("负场")
    private Integer losses;

    @ApiModelProperty("平场")
    private Integer draws;

    @ApiModelProperty("胜率(%)")
    private BigDecimal winRate;

    @ApiModelProperty("当前连胜/连败(正连胜,负连败)")
    private Integer currentStreak;

    @ApiModelProperty("最高连胜")
    private Integer maxStreak;

    @ApiModelProperty("累计造成伤害")
    private Integer totalDamageDealt;

    @ApiModelProperty("累计承受伤害")
    private Integer totalDamageTaken;

    @ApiModelProperty("累计投掷雪球数")
    private Integer totalSnowballsThrown;

    @ApiModelProperty("累计命中雪球数")
    private Integer totalSnowballsHit;

    @ApiModelProperty("命中率(%)")
    private BigDecimal hitRate;

    @TableField(fill = FieldFill.INSERT)
    @ApiModelProperty("创建时间")
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    @ApiModelProperty("更新时间")
    private LocalDateTime updatedAt;
}
