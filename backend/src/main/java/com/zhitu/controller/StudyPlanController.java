package com.zhitu.controller;

import com.zhitu.dto.Result;
import com.zhitu.service.NotificationService;
import com.zhitu.service.StudyPlanService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class StudyPlanController {

    private final StudyPlanService planService;
    private final NotificationService notificationService;

    public StudyPlanController(StudyPlanService planService, NotificationService notificationService) {
        this.planService = planService;
        this.notificationService = notificationService;
    }

    /** 生成/刷新学习计划 */
    @PostMapping("/study-plan/generate")
    public Result<List<Map<String, Object>>> generatePlan(Authentication auth,
                                                           @RequestParam(defaultValue = "7") int days) {
        Long userId = (Long) auth.getPrincipal();
        List<Map<String, Object>> plans = planService.generateStudyPlan(userId, days);
        // 生成计划后同步站内通知，文案引用计划里实际出现的本专业课程
        notificationService.notifyStudyPlanGenerated(userId, plans);
        return Result.success("学习计划已生成", plans);
    }

    /** 获取当前计划 */
    @GetMapping("/study-plan")
    public Result<List<Map<String, Object>>> getPlan(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(planService.getCurrentPlan(userId));
    }

    /** 最近学习打卡记录（用于页面回看，按时间倒序） */
    @GetMapping("/study-plan/records")
    public Result<List<Map<String, Object>>> getRecords(Authentication auth,
                                                        @RequestParam(defaultValue = "20") int limit) {
        Long userId = (Long) auth.getPrincipal();
        return Result.success(planService.listRecentCheckins(userId, limit));
    }

    /** 记录学习 + AI分析 */
    @PostMapping("/study-plan/record")
    public Result<Map<String, Object>> record(Authentication auth,
                                               @RequestBody Map<String, Object> body) {
        Long userId = (Long) auth.getPrincipal();
        String content = body.get("content") == null ? "" : String.valueOf(body.get("content"));
        int minutes = toInt(body.get("minutes"), 30);
        int courseId = toInt(body.get("courseId"), 1);
        Map<String, Object> analysis = planService.recordAndAnalyze(userId, content, minutes, courseId);
        return Result.success("学习已记录，AI分析完成", analysis);
    }

    /**
     * 学习日历：按天返回某个月的打卡记录与学习计划。
     * 前端用它渲染月历（有记录 / 有计划的日子打点），点某一天再看当天详情。
     */
    @GetMapping("/study-plan/calendar")
    public Result<Map<String, Object>> calendar(Authentication auth,
                                                @RequestParam(required = false) Integer year,
                                                @RequestParam(required = false) Integer month) {
        Long userId = (Long) auth.getPrincipal();
        LocalDate today = LocalDate.now();
        int y = year == null ? today.getYear() : year;
        int m = month == null ? today.getMonthValue() : month;
        if (m < 1 || m > 12) m = today.getMonthValue();
        return Result.success(planService.getCalendar(userId, y, m));
    }

    /** 学生自己添加一条学习计划（source=SELF，AI 重新规划时不会被覆盖） */
    @PostMapping("/study-plan/item")
    public Result<Map<String, Object>> addItem(Authentication auth, @RequestBody Map<String, Object> body) {
        Long userId = (Long) auth.getPrincipal();
        String date = body.get("date") == null ? null : String.valueOf(body.get("date"));
        String content = body.get("content") == null ? "" : String.valueOf(body.get("content"));
        Map<String, Object> item = planService.addPlanItem(userId, date, content);
        return Result.success("计划已添加", item);
    }

    /** 修改自己的一条学习计划：改内容，或勾选完成 / 取消完成 */
    @PutMapping("/study-plan/item/{id}")
    public Result<Map<String, Object>> updateItem(Authentication auth, @PathVariable Long id,
                                                  @RequestBody Map<String, Object> body) {
        Long userId = (Long) auth.getPrincipal();
        if (!body.containsKey("content") && !body.containsKey("completed")) {
            return Result.error(400, "请提供要修改的内容");
        }
        String content = body.containsKey("content") && body.get("content") != null
            ? String.valueOf(body.get("content")) : null;
        Boolean completed = body.containsKey("completed") ? toBoolean(body.get("completed")) : null;
        Map<String, Object> item = planService.updatePlanItem(userId, id, content, completed);
        if (item == null) {
            return Result.error(404, "学习计划不存在或无权修改");
        }
        return Result.success("计划已更新", item);
    }

    /** 删除自己的一条学习计划 */
    @DeleteMapping("/study-plan/item/{id}")
    public Result<Void> deleteItem(Authentication auth, @PathVariable Long id) {
        Long userId = (Long) auth.getPrincipal();
        if (!planService.deletePlanItem(userId, id)) {
            return Result.error(404, "学习计划不存在或无权删除");
        }
        return Result.success("计划已删除");
    }

    private Boolean toBoolean(Object value) {
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        if (value instanceof String) return "true".equalsIgnoreCase(((String) value).trim()) || "1".equals(((String) value).trim());
        return null;
    }

    /** 宽松地把请求体中的值转成 int，避免前端传 null 或字符串时抛 ClassCastException */
    private int toInt(Object value, int defaultValue) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt(((String) value).trim());
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }
}
