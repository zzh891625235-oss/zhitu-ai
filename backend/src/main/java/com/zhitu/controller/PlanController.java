package com.zhitu.controller;

import com.zhitu.dto.Result;
import com.zhitu.service.FourYearPlanService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 四年规划控制器
 */
@RestController
@RequestMapping("/api")
public class PlanController {

    private final FourYearPlanService planService;

    public PlanController(FourYearPlanService planService) {
        this.planService = planService;
    }

    /** AI生成四年规划 */
    @PostMapping("/ai/generate-plan")
    public Result<Map<String, Object>> generatePlan(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Map<String, Object> plan = planService.generatePlan(userId);
        return Result.success("四年规划生成成功", plan);
    }

    /**
     * 获取四年规划。
     *
     * 「尚未生成」是正常状态而不是错误：首页/规划页在用户还没点生成时会主动来查，
     * 若这里返回 404，前端拦截器会弹一条红色的「请先初始化档案」，
     * 让已经初始化过档案的用户误以为流程坏了。因此统一返回 200 + data=null，
     * 由前端根据 data 是否为空展示引导按钮。
     */
    @GetMapping("/plan/four-year")
    public Result<Map<String, Object>> getPlan(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        Map<String, Object> plan = planService.getPlan(userId);
        if (plan == null) {
            return Result.success("尚未生成四年规划", null);
        }
        return Result.success(plan);
    }

    /**
     * 按最新竞赛库刷新某一学年的竞赛建议。
     * 竞赛每年都会换，长期规划里的竞赛一栏不能写死，前端每个学年都有「AI 更新」按钮。
     */
    @PostMapping("/plan/four-year/competitions/refresh")
    public Result<Map<String, Object>> refreshCompetitions(Authentication auth,
                                                            @RequestBody Map<String, Object> body) {
        Long userId = (Long) auth.getPrincipal();
        String grade = body.get("grade") == null ? null : String.valueOf(body.get("grade"));
        Map<String, Object> plan = planService.refreshCompetitions(userId, grade);
        return Result.success("该学年的竞赛建议已更新", plan);
    }

    /** 手动编辑某一学年的竞赛建议列表 */
    @PutMapping("/plan/four-year/competitions")
    public Result<Map<String, Object>> updateCompetitions(Authentication auth,
                                                           @RequestBody Map<String, Object> body) {
        Long userId = (Long) auth.getPrincipal();
        String grade = body.get("grade") == null ? null : String.valueOf(body.get("grade"));
        java.util.List<String> competitions = new java.util.ArrayList<>();
        Object raw = body.get("competitions");
        if (raw instanceof java.util.List) {
            for (Object item : (java.util.List<?>) raw) {
                if (item != null) competitions.add(String.valueOf(item));
            }
        }
        Map<String, Object> plan = planService.updateCompetitions(userId, grade, competitions);
        return Result.success("竞赛列表已保存", plan);
    }
}
