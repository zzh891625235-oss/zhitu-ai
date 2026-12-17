package com.zhitu.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 学生从「竞赛中心」加入四年规划（AI 成长规划）的竞赛。
 *
 * 与 ai_plan 里 AI 生成的竞赛建议分开存：竞赛每年会变，AI 建议可一键重刷；
 * 学生手动加入的竞赛属于个人选择，不能被 AI 重规划覆盖，换专业时随其它衍生数据一起清空。
 */
@Data
@TableName("competition_plan")
public class CompetitionPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long competitionId;
    private String competitionName;
    /** 学年：freshman / sophomore / junior / senior */
    private String grade;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
