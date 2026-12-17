package com.zhitu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhitu.exception.ProfileNotReadyException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhitu.ai.AIService;
import com.zhitu.ai.MajorDirection;
import com.zhitu.entity.*;
import com.zhitu.mapper.*;
import com.zhitu.service.StudyPlanService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class StudyPlanServiceImpl implements StudyPlanService {

    private final StudyPlanMapper planMapper;
    private final LearningRecordMapper recordMapper;
    private final StudyCheckinMapper checkinMapper;
    private final CourseMapper courseMapper;
    private final StudentProfileMapper profileMapper;
    private final MajorMapper majorMapper;
    private final AIService aiService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public StudyPlanServiceImpl(StudyPlanMapper planMapper, LearningRecordMapper recordMapper,
                                 StudyCheckinMapper checkinMapper, CourseMapper courseMapper,
                                 StudentProfileMapper profileMapper, MajorMapper majorMapper,
                                 AIService aiService) {
        this.planMapper = planMapper;
        this.recordMapper = recordMapper;
        this.checkinMapper = checkinMapper;
        this.courseMapper = courseMapper;
        this.profileMapper = profileMapper;
        this.majorMapper = majorMapper;
        this.aiService = aiService;
    }

    @Override
    public List<Map<String, Object>> generateStudyPlan(Long userId, int days) {
        StudentProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, userId));
        if (profile == null) throw new ProfileNotReadyException();

        // 获取最近学习记录用于分析
        List<LearningRecord> recentRecords = recordMapper.selectList(
            new LambdaQueryWrapper<LearningRecord>()
                .eq(LearningRecord::getUserId, userId)
                .orderByDesc(LearningRecord::getCreatedAt)
                .last("LIMIT 10"));

        // 清除旧计划：连同「今天及以后」的旧 AI 计划一起删除。
        // 旧写法只删 planDate < today，重复点击「重新规划」会把新计划叠加到旧计划上，
        // 页面刷新后同一天出现多份计划（实测重复几次后 7 天变成 35 条）。
        // 只删 source=AI 的计划：学生自己添加的计划（source=SELF）在重新规划时必须保留。
        planMapper.delete(new LambdaQueryWrapper<StudyPlan>()
            .eq(StudyPlan::getUserId, userId)
            .ge(StudyPlan::getPlanDate, LocalDate.now())
            .and(w -> w.eq(StudyPlan::getSource, "AI").or().isNull(StudyPlan::getSource)));

        try {
            String prompt = buildPrompt();
            String msg = buildUserMessage(profile, recentRecords, days);
            String aiResp = aiService.chatForUser(userId, prompt, msg);
            String json = extractJson(aiResp);
            List<Map<String, Object>> plans = objectMapper.readValue(json,
                new TypeReference<List<Map<String, Object>>>() {});

            // AI 降级时返回离线模板文本，extractJson 会退化成 "[]"，
            // 这里校验后走规则模板，避免学习计划页空白
            if (plans.isEmpty() || plans.get(0).get("task") == null) {
                buildFallbackPlan(profile, recentRecords, days, userId);
            } else {
                savePlans(userId, plans);
            }
            // 对外统一返回展示结构（date/content/completed），
            // 与 GET /study-plan 保持一致；AI 原始字段是 day/course/task/duration，
            // 直接返回会让前端把 date 解析成 Invalid Date，显示成 NaN/NaN。
            return getCurrentPlan(userId);
        } catch (Exception e) {
            buildFallbackPlan(profile, recentRecords, days, userId);
            return getCurrentPlan(userId);
        }
    }

    @Override
    public List<Map<String, Object>> getCurrentPlan(Long userId) {
        LocalDate today = LocalDate.now();
        List<StudyPlan> plans = planMapper.selectList(
            new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, userId)
                .ge(StudyPlan::getPlanDate, today)
                .orderByAsc(StudyPlan::getPlanDate));

        List<Map<String, Object>> result = new ArrayList<>();
        for (StudyPlan sp : plans) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", sp.getId());
            item.put("date", sp.getPlanDate().toString());
            item.put("content", sp.getContent());
            item.put("completed", sp.getIsCompleted() != null && sp.getIsCompleted() == 1);
            item.put("source", normalizeSource(sp.getSource()));
            result.add(item);
        }
        return result;
    }

    @Override
    public Map<String, Object> recordAndAnalyze(Long userId, String content, int minutes, int courseId) {
        // 每次打卡写一条流水：可回看、不覆盖历史内容（同一门课多次打卡也能各留一条）
        StudyCheckin checkin = new StudyCheckin();
        checkin.setUserId(userId);
        checkin.setCourseId((long) courseId);
        checkin.setContent(content);
        checkin.setMinutes(minutes);
        checkinMapper.insert(checkin);

        // 保存学习记录。learning_record 上有唯一键 (user_id, course_id)，
        // 同一学生对同一课程多次打卡时直接 insert 会抛 DuplicateKeyException（表现为 500）。
        // 这里改为「存在则累加时长并更新内容，不存在才插入」，保证打卡可重复执行。
        LearningRecord existing = recordMapper.selectOne(
            new LambdaQueryWrapper<LearningRecord>()
                .eq(LearningRecord::getUserId, userId)
                .eq(LearningRecord::getCourseId, (long) courseId)
                .last("LIMIT 1"));
        if (existing == null) {
            LearningRecord record = new LearningRecord();
            record.setUserId(userId);
            record.setCourseId((long) courseId);
            record.setStudyMinutes(minutes);
            record.setNotes(content);
            record.setStatus("IN_PROGRESS");
            record.setProgress(minutes > 60 ? 50 : 25);
            recordMapper.insert(record);
        } else {
            int accumulated = (existing.getStudyMinutes() == null ? 0 : existing.getStudyMinutes()) + minutes;
            existing.setStudyMinutes(accumulated);
            existing.setNotes(content);
            existing.setStatus("IN_PROGRESS");
            existing.setProgress(accumulated > 60 ? 50 : 25);
            recordMapper.updateById(existing);
        }

        // 获取最新记录统计
        List<LearningRecord> records = recordMapper.selectList(
            new LambdaQueryWrapper<LearningRecord>()
                .eq(LearningRecord::getUserId, userId)
                .orderByDesc(LearningRecord::getCreatedAt)
                .last("LIMIT 20"));
        int totalMinutes = records.stream().mapToInt(LearningRecord::getStudyMinutes).sum();
        int courseCovered = (int) records.stream().map(LearningRecord::getCourseId).distinct().count();
        Long checkinCount = checkinMapper.selectCount(
            new LambdaQueryWrapper<StudyCheckin>().eq(StudyCheckin::getUserId, userId));

        // AI分析
        Map<String, Object> analysis = new LinkedHashMap<>();
        analysis.put("totalMinutes", totalMinutes);
        analysis.put("coursesCovered", courseCovered);
        // 打卡条数以流水表为准，避免与「课程数」混淆
        analysis.put("recordCount", checkinCount == null ? 0 : checkinCount.intValue());

        // 学习连续性分析
        String consistency;
        if (totalMinutes > 600) consistency = "学习势头很好，保持！";
        else if (totalMinutes > 300) consistency = "学习稳定，可以适当增加强度";
        else consistency = "学习时间偏少，建议每天至少坚持1小时";

        analysis.put("consistency", consistency);
        analysis.put("suggestion", generateSuggestion(records));
        analysis.put("mood", totalMinutes > 400 ? "excellent" : totalMinutes > 200 ? "good" : "needs_effort");

        return analysis;
    }

    @Override
    public List<Map<String, Object>> listRecentCheckins(Long userId, int limit) {
        int size = Math.max(1, Math.min(limit, 100));
        List<StudyCheckin> rows = checkinMapper.selectList(
            new LambdaQueryWrapper<StudyCheckin>()
                .eq(StudyCheckin::getUserId, userId)
                .orderByDesc(StudyCheckin::getCreatedAt)
                .orderByDesc(StudyCheckin::getId)
                .last("LIMIT " + size));
        List<Map<String, Object>> result = new ArrayList<>();
        if (rows.isEmpty()) {
            return result;
        }
        // 一次性查出涉及到的课程名，避免逐条查询
        Set<Long> courseIds = rows.stream()
            .map(StudyCheckin::getCourseId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> courseNames = new HashMap<>();
        if (!courseIds.isEmpty()) {
            for (Course c : courseMapper.selectBatchIds(courseIds)) {
                courseNames.put(c.getId(), c.getName());
            }
        }
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        for (StudyCheckin r : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("courseId", r.getCourseId());
            item.put("courseName", courseNames.getOrDefault(r.getCourseId(), ""));
            item.put("content", r.getContent());
            item.put("minutes", r.getMinutes() == null ? 0 : r.getMinutes());
            item.put("time", r.getCreatedAt() == null ? "" : r.getCreatedAt().format(fmt));
            result.add(item);
        }
        return result;
    }

    @Override
    public Map<String, Object> getCalendar(Long userId, int year, int month) {
        YearMonth ym;
        try {
            ym = YearMonth.of(year, month);
        } catch (Exception e) {
            ym = YearMonth.now();
        }
        LocalDate firstDay = ym.atDay(1);
        LocalDate lastDay = ym.atEndOfMonth();
        LocalDateTime start = firstDay.atStartOfDay();
        LocalDateTime end = lastDay.plusDays(1).atStartOfDay();

        // 打卡流水：按 created_at 落在本月范围内
        List<StudyCheckin> checkins = checkinMapper.selectList(
            new LambdaQueryWrapper<StudyCheckin>()
                .eq(StudyCheckin::getUserId, userId)
                .ge(StudyCheckin::getCreatedAt, start)
                .lt(StudyCheckin::getCreatedAt, end)
                .orderByAsc(StudyCheckin::getCreatedAt)
                .orderByAsc(StudyCheckin::getId));
        // 学习计划：按 plan_date 落在本月范围内
        List<StudyPlan> plans = planMapper.selectList(
            new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, userId)
                .ge(StudyPlan::getPlanDate, firstDay)
                .le(StudyPlan::getPlanDate, lastDay)
                .orderByAsc(StudyPlan::getPlanDate)
                .orderByAsc(StudyPlan::getId));

        Map<Long, String> courseNames = resolveCourseNames(checkins);
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        TreeMap<String, Map<String, Object>> byDate = new TreeMap<>();
        int monthMinutes = 0;

        for (StudyCheckin c : checkins) {
            if (c.getCreatedAt() == null) {
                continue;
            }
            String key = c.getCreatedAt().toLocalDate().toString();
            Map<String, Object> day = dayBucket(byDate, key);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("courseId", c.getCourseId());
            item.put("courseName", courseNames.getOrDefault(c.getCourseId(), ""));
            item.put("content", c.getContent());
            int minutes = c.getMinutes() == null ? 0 : c.getMinutes();
            item.put("minutes", minutes);
            item.put("time", c.getCreatedAt().format(timeFmt));
            item.put("clock", c.getCreatedAt().format(DateTimeFormatter.ofPattern("HH:mm")));
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> list = (List<Map<String, Object>>) day.get("checkins");
            list.add(item);
            day.put("minutes", ((Integer) day.get("minutes")) + minutes);
            day.put("checkinCount", ((Integer) day.get("checkinCount")) + 1);
            monthMinutes += minutes;
        }
        int monthCheckins = 0;
        for (StudyCheckin ignored : checkins) {
            if (ignored.getCreatedAt() != null) {
                monthCheckins++;
            }
        }
        for (StudyPlan sp : plans) {
            if (sp.getPlanDate() == null) {
                continue;
            }
            String key = sp.getPlanDate().toString();
            Map<String, Object> day = dayBucket(byDate, key);
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> list = (List<Map<String, Object>>) day.get("plans");
            list.add(planToMap(sp));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("year", ym.getYear());
        result.put("month", ym.getMonthValue());
        result.put("today", LocalDate.now().toString());
        result.put("monthMinutes", monthMinutes);
        result.put("monthCheckins", monthCheckins);
        result.put("days", byDate);
        return result;
    }

    private Map<String, Object> dayBucket(TreeMap<String, Map<String, Object>> byDate, String key) {
        Map<String, Object> day = byDate.get(key);
        if (day == null) {
            day = new LinkedHashMap<>();
            day.put("minutes", 0);
            day.put("checkinCount", 0);
            day.put("checkins", new ArrayList<Map<String, Object>>());
            day.put("plans", new ArrayList<Map<String, Object>>());
            byDate.put(key, day);
        }
        return day;
    }

    @Override
    public Map<String, Object> addPlanItem(Long userId, String date, String content) {
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException("计划内容不能为空");
        }
        if (text.length() > 200) {
            text = text.substring(0, 200);
        }
        LocalDate planDate;
        try {
            planDate = (date == null || date.trim().isEmpty()) ? LocalDate.now() : LocalDate.parse(date.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("日期格式不正确，应为 YYYY-MM-DD");
        }
        if (planDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("只能给自己添加今天或以后的学习计划");
        }
        StudyPlan sp = new StudyPlan();
        sp.setUserId(userId);
        sp.setPlanDate(planDate);
        sp.setContent(text);
        sp.setIsCompleted(0);
        sp.setSource("SELF");
        planMapper.insert(sp);
        return planToMap(sp);
    }

    @Override
    public Map<String, Object> updatePlanItem(Long userId, Long id, String content, Boolean completed) {
        StudyPlan sp = id == null ? null : planMapper.selectById(id);
        if (sp == null || !Objects.equals(sp.getUserId(), userId)) {
            return null;
        }
        if (content != null) {
            String text = content.trim();
            if (text.isEmpty()) {
                throw new IllegalArgumentException("计划内容不能为空");
            }
            if (text.length() > 200) {
                text = text.substring(0, 200);
            }
            sp.setContent(text);
        }
        if (completed != null) {
            sp.setIsCompleted(completed ? 1 : 0);
        }
        planMapper.updateById(sp);
        return planToMap(sp);
    }

    @Override
    public boolean deletePlanItem(Long userId, Long id) {
        StudyPlan sp = id == null ? null : planMapper.selectById(id);
        if (sp == null || !Objects.equals(sp.getUserId(), userId)) {
            return false;
        }
        planMapper.deleteById(id);
        return true;
    }

    private Map<String, Object> planToMap(StudyPlan sp) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", sp.getId());
        item.put("date", sp.getPlanDate() == null ? "" : sp.getPlanDate().toString());
        item.put("content", sp.getContent());
        item.put("completed", sp.getIsCompleted() != null && sp.getIsCompleted() == 1);
        item.put("source", normalizeSource(sp.getSource()));
        return item;
    }

    /** 旧数据没有 source 字段时按 AI 生成处理 */
    private String normalizeSource(String source) {
        return "SELF".equalsIgnoreCase(source) ? "SELF" : "AI";
    }

    private Map<Long, String> resolveCourseNames(List<StudyCheckin> rows) {
        Set<Long> courseIds = rows.stream()
            .map(StudyCheckin::getCourseId)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
        Map<Long, String> courseNames = new HashMap<>();
        if (!courseIds.isEmpty()) {
            try {
                for (Course c : courseMapper.selectBatchIds(courseIds)) {
                    courseNames.put(c.getId(), c.getName());
                }
            } catch (Exception ignored) {
                // 课程表异常不应导致日历加载失败
            }
        }
        return courseNames;
    }

    private String generateSuggestion(List<LearningRecord> records) {
        if (records.isEmpty()) return "开始你的第一条学习记录吧！";
        long courseCount = records.stream().map(LearningRecord::getCourseId).distinct().count();
        if (courseCount <= 1) return "建议拓宽学习范围，不要只学一门课";
        return "继续保持多样化的学习节奏，注意复习巩固";
    }

    private String buildPrompt() {
        return "你是学习计划专家。根据学生情况生成未来N天学习计划。严格输出JSON数组：\n" +
               "[{\"day\":1,\"course\":\"课程名\",\"task\":\"学习任务\",\"duration\":\"预估时长\"}]\n" +
               "根据学生的弱项多安排薄弱环节的练习。";
    }

    private String buildUserMessage(StudentProfile p, List<LearningRecord> records, int days) {
        String majorName = resolveMajorName(p.getMajorId());
        MajorDirection direction = MajorDirection.resolve(majorName);
        StringBuilder sb = new StringBuilder();
        sb.append("专业：").append(majorName).append("（").append(direction.label()).append("）")
          .append("，年级：").append(p.getGrade()).append("\n");
        // 计算机 / 电子信息方向才看那 9 项技术自评；其它方向用专业方向的课程范围约束
        if (MajorDirection.isIT(majorName)) {
            sb.append("编程基础：").append(p.getProgrammingLevel())
              .append("，Java：").append(p.getJavaLevel())
              .append("，Python：").append(p.getPythonLevel())
              .append("，数据结构：").append(p.getDsLevel()).append("\n");
        } else {
            sb.append("本专业方向核心课程参考：");
            for (String c : directionPool(direction)) {
                sb.append(c).append("、");
            }
            sb.append("\n");
        }
        if (!records.isEmpty()) {
            sb.append("最近学习记录：\n");
            for (LearningRecord r : records) {
                sb.append("- 课程").append(r.getCourseId()).append("：").append(r.getNotes())
                  .append("（").append(r.getStudyMinutes()).append("分钟）\n");
            }
        }
        sb.append("请生成未来").append(days).append("天的学习计划，内容必须贴合上述专业方向。");
        return sb.toString();
    }

    /** 查询专业名称；专业表不可用时回退为「未填写」，避免影响计划生成 */
    private String resolveMajorName(Long majorId) {
        if (majorId == null) {
            return "未填写";
        }
        try {
            Major major = majorMapper.selectById(majorId);
            return major == null ? "未填写" : major.getName();
        } catch (Exception e) {
            return "未填写";
        }
    }

    /** 把方向四年规划里的课程拼成去重的课程池，作为计划的选题范围 */
    private List<String> directionPool(MajorDirection direction) {
        List<String> pool = new ArrayList<>();
        for (MajorDirection.YearPlan y : direction.years()) {
            for (String c : y.courses) {
                if (!pool.contains(c)) {
                    pool.add(c);
                }
            }
        }
        if (pool.isEmpty()) {
            pool.add("专业核心课程");
        }
        return pool;
    }

    private int gradeIndex(String grade) {
        if ("大一".equals(grade)) return 0;
        if ("大二".equals(grade)) return 1;
        if ("大三".equals(grade)) return 2;
        if ("大四".equals(grade)) return 3;
        return 1;
    }

    private String extractJson(String text) {
        int s = text.indexOf("["), e = text.lastIndexOf("]");
        return (s >= 0 && e > s) ? text.substring(s, e + 1) : "[]";
    }

    private void savePlans(Long userId, List<Map<String, Object>> plans) {
        LocalDate today = LocalDate.now();
        for (Map<String, Object> p : plans) {
            StudyPlan sp = new StudyPlan();
            sp.setUserId(userId);
            int dayOffset = toDayOffset(p.get("day"));
            sp.setPlanDate(today.plusDays(dayOffset - 1));
            Object task = p.get("task");
            sp.setContent(task == null ? "" : String.valueOf(task));
            sp.setIsCompleted(0);
            sp.setSource("AI");
            planMapper.insert(sp);
        }
    }

    /** 宽松解析 AI 返回的 day（可能是数字、字符串或缺失），统一落到第 1 天及以后 */
    private int toDayOffset(Object day) {
        int d = 0;
        if (day instanceof Number) {
            d = ((Number) day).intValue();
        } else if (day != null) {
            try {
                d = Integer.parseInt(String.valueOf(day).trim());
            } catch (NumberFormatException ignored) {
                // 保留默认值 1
            }
        }
        return d < 1 ? 1 : d;
    }

    private List<Map<String, Object>> buildFallbackPlan(StudentProfile p, List<LearningRecord> records, int days, Long userId) {
        List<Map<String, Object>> plans = new ArrayList<>();

        // 课程池来自「专业方向」而不是写死的计算机课程：
        // 护理专业的学生不该被安排「数据结构 / Spring Boot」。
        String majorName = resolveMajorName(p.getMajorId());
        MajorDirection direction = MajorDirection.resolve(majorName);
        MajorDirection.YearPlan[] years = direction.years();
        List<String> pool = directionPool(direction);

        // 先按当前年级锁定本年最该攻的一门课
        int gradeIdx = Math.min(Math.max(gradeIndex(p.getGrade()), 0), years.length - 1);
        MajorDirection.YearPlan current = years[gradeIdx];
        String focus = current.courses.isEmpty() ? pool.get(0) : current.courses.get(0);

        // 计算机 / 电子信息方向再叠加一次弱项判断（那 9 项自评只对该方向有意义）
        if (MajorDirection.isIT(majorName)) {
            if ("BEGINNER".equals(p.getDsLevel()) && pool.contains("数据结构")) {
                focus = "数据结构";
            } else if ("BEGINNER".equals(p.getJavaLevel()) && pool.contains("Java程序设计")) {
                focus = "Java程序设计";
            } else if ("BEGINNER".equals(p.getPythonLevel()) && pool.contains("Python程序设计")) {
                focus = "Python程序设计";
            }
        }

        String[] itTasks = {"基础语法复习", "核心概念梳理", "每日一题练习", "动手写一个小功能", "整理错题与笔记"};
        String[] commonTasks = {"梳理知识框架并做笔记", "完成配套习题与例题", "做一个小实验 / 小作品",
                                "复习本周内容并查漏补缺", "整理错题与薄弱点"};
        boolean it = MajorDirection.isIT(majorName);
        String[] tasks = it ? itTasks : commonTasks;

        for (int i = 0; i < days; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("day", i + 1);
            // 弱项多安排
            if (i % 3 == 0) {
                item.put("course", focus);
                item.put("task", "重点攻克「" + focus + "」的薄弱环节");
                item.put("duration", "60分钟");
            } else {
                String course = pool.get(i % pool.size());
                item.put("course", course);
                item.put("task", tasks[i % tasks.length]);
                item.put("duration", "45分钟");
            }
            plans.add(item);
        }
        savePlans(userId, plans);
        return plans;
    }
}

