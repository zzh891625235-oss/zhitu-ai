package com.zhitu.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * 学习打卡流水：每次点击「打卡」都会新增一条，用于在页面上回看打卡记录。
 *
 * 与 learning_record 的区别：learning_record 按 (user_id, course_id) 唯一，
 * 只保存每门课程的累计时长与进度；同一门课重复打卡时 notes 会被覆盖、看不到历史。
 * 因此打卡内容另存本表，一条打卡一行，不覆盖旧记录。
 */
@Data
@TableName("study_checkin")
public class StudyCheckin {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long courseId;
    private String content;
    private Integer minutes;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
