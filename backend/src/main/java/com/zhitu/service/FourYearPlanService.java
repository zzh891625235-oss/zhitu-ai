package com.zhitu.service;

import java.util.List;
import java.util.Map;

public interface FourYearPlanService {
    /** 生成大学四年规划 */
    Map<String, Object> generatePlan(Long userId);

    /** 获取已有的四年规划 */
    Map<String, Object> getPlan(Long userId);

    /**
     * 按最新竞赛库重新生成某一学年的竞赛建议（AI 优先，无 Key 时用专业相关度 + 难度规则兜底）。
     * 竞赛每年都会更新，长期计划里的竞赛一栏需要可以「一键刷新」。
     */
    Map<String, Object> refreshCompetitions(Long userId, String grade);

    /** 手动编辑某一学年的竞赛建议列表 */
    Map<String, Object> updateCompetitions(Long userId, String grade, List<String> competitions);
}
