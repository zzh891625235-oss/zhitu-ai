package com.zhitu.controller;

import com.zhitu.dto.Result;
import com.zhitu.service.CompetitionPlanService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 竞赛加入四年规划（按学年归档）接口。
 *
 * 放在 /api/competition-plan 而不是 /api/competitions 下：
 * /api/competitions/** 在安全配置里是公开只读的，这里的加入 / 移出必须登录后才能操作。
 */
@RestController
@RequestMapping("/api/competition-plan")
public class CompetitionPlanController {

    private final CompetitionPlanService competitionPlanService;

    public CompetitionPlanController(CompetitionPlanService competitionPlanService) {
        this.competitionPlanService = competitionPlanService;
    }

    /** 我已加入的竞赛（含所属学年） */
    @GetMapping
    public Result<List<Map<String, Object>>> list(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(competitionPlanService.listMine(userId));
    }

    /** 把某场竞赛加入指定学年；重复加入视为改到该学年 */
    @PostMapping
    public Result<List<Map<String, Object>>> join(Authentication auth, @RequestBody Map<String, Object> body) {
        Long userId = (Long) auth.getPrincipal();
        Long competitionId = toLong(body.get("competitionId"));
        String grade = body.get("grade") == null ? null : String.valueOf(body.get("grade"));
        List<Map<String, Object>> list = competitionPlanService.join(userId, competitionId, grade);
        String label = CompetitionPlanService.gradeLabel(CompetitionPlanService.normalizeGrade(grade));
        return Result.success("已加入「" + label + "」的竞赛计划，可在 AI 大学四年规划中查看", list);
    }

    /** 从计划中移出某场竞赛 */
    @DeleteMapping("/{competitionId}")
    public Result<List<Map<String, Object>>> remove(Authentication auth, @PathVariable Long competitionId) {
        Long userId = (Long) auth.getPrincipal();
        boolean removed = competitionPlanService.remove(userId, competitionId);
        if (!removed) {
            return Result.error(404, "该竞赛不在你的计划中");
        }
        return Result.success("已从成长规划中移出", competitionPlanService.listMine(userId));
    }

    private Long toLong(Object value) {
        if (value instanceof Number) return ((Number) value).longValue();
        if (value instanceof String) {
            try {
                return Long.parseLong(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
