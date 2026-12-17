package com.zhitu.service;

import java.util.List;
import java.util.Map;

public interface StudyPlanService {
    /** AI生成/调整学习计划 */
    List<Map<String, Object>> generateStudyPlan(Long userId, int days);

    /** 获取当前学习计划 */
    List<Map<String, Object>> getCurrentPlan(Long userId);

    /** 记录今日学习并触发AI分析 */
    Map<String, Object> recordAndAnalyze(Long userId, String content, int minutes, int courseId);

    /** 最近的学习打卡记录（按时间倒序） */
    List<Map<String, Object>> listRecentCheckins(Long userId, int limit);

    /**
     * 某月学习日历：按天聚合同一天的打卡记录与学习计划。
     * 页面用月历展示记录，点击某一天再看当天详情，避免长列表把今日计划挤到最下面。
     */
    Map<String, Object> getCalendar(Long userId, int year, int month);

    /** 学生自己添加一条学习计划（source=SELF）；日期必须是今天或以后 */
    Map<String, Object> addPlanItem(Long userId, String date, String content);

    /** 修改一条学习计划的内容或完成状态；只能改自己的计划，返回 null 表示不存在或无权修改 */
    Map<String, Object> updatePlanItem(Long userId, Long id, String content, Boolean completed);

    /** 删除一条学习计划；只能删自己的计划 */
    boolean deletePlanItem(Long userId, Long id);
}
