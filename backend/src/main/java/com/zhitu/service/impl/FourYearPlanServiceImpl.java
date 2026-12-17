package com.zhitu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhitu.exception.ProfileNotReadyException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhitu.ai.AIService;
import com.zhitu.ai.CompetitionMajorMatcher;
import com.zhitu.ai.CompetitionRegistrationLink;
import com.zhitu.ai.MajorDirection;
import com.zhitu.entity.AiPlan;
import com.zhitu.entity.Competition;
import com.zhitu.entity.Major;
import com.zhitu.entity.StudentProfile;
import com.zhitu.entity.User;
import com.zhitu.exception.BusinessException;
import com.zhitu.mapper.AiPlanMapper;
import com.zhitu.mapper.CompetitionMapper;
import com.zhitu.mapper.MajorMapper;
import com.zhitu.mapper.StudentProfileMapper;
import com.zhitu.mapper.UserMapper;
import com.zhitu.service.CompetitionPlanService;
import com.zhitu.service.FourYearPlanService;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class FourYearPlanServiceImpl implements FourYearPlanService {

    private final StudentProfileMapper profileMapper;
    private final UserMapper userMapper;
    private final AiPlanMapper aiPlanMapper;
    private final MajorMapper majorMapper;
    private final AIService aiService;
    private final CompetitionMapper competitionMapper;
    private final CompetitionPlanService competitionPlanService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public FourYearPlanServiceImpl(StudentProfileMapper profileMapper, UserMapper userMapper,
                                    AiPlanMapper aiPlanMapper, MajorMapper majorMapper,
                                    AIService aiService, CompetitionMapper competitionMapper,
                                    CompetitionPlanService competitionPlanService) {
        this.profileMapper = profileMapper;
        this.userMapper = userMapper;
        this.aiPlanMapper = aiPlanMapper;
        this.majorMapper = majorMapper;
        this.aiService = aiService;
        this.competitionMapper = competitionMapper;
        this.competitionPlanService = competitionPlanService;
    }

    @Override
    public Map<String, Object> generatePlan(Long userId) {
        StudentProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, userId));
        if (profile == null) throw new ProfileNotReadyException();

        User user = userMapper.selectById(userId);
        String systemPrompt = buildSystemPrompt();
        String userMessage = buildUserMessage(profile, user);

        try {
            String aiResponse = aiService.chatForUser(userId, systemPrompt, userMessage);
            String jsonStr = extractJson(aiResponse);
            Map<String, Object> plan = objectMapper.readValue(jsonStr,
                new TypeReference<Map<String, Object>>() {});

            // AI 降级时返回的是离线模板文本，extractJson 会退化成 "{}"，
            // 这里必须校验，否则会把一份空规划存进数据库
            if (plan.isEmpty() || plan.get("freshman") == null) {
                Map<String, Object> fallback = buildFallbackPlan(profile);
                savePlan(userId, fallback);
                return withJoined(userId, fallback);
            }

            // 保存到数据库
            savePlan(userId, plan);
            return withJoined(userId, plan);
        } catch (Exception e) {
            Map<String, Object> fallback = buildFallbackPlan(profile);
            savePlan(userId, fallback);
            return withJoined(userId, fallback);
        }
    }

    @Override
    public Map<String, Object> getPlan(Long userId) {
        Map<String, Object> stored = loadStoredPlan(userId);
        return stored == null ? null : withJoined(userId, stored);
    }

    /** 从数据库读出原始规划 JSON（不含 joinedCompetitions 这类响应期计算字段） */
    private Map<String, Object> loadStoredPlan(Long userId) {
        AiPlan aiPlan = aiPlanMapper.selectOne(
            new LambdaQueryWrapper<AiPlan>()
                .eq(AiPlan::getUserId, userId)
                .eq(AiPlan::getPlanType, "FOUR_YEAR")
                .orderByDesc(AiPlan::getCreatedAt)
                .last("LIMIT 1"));
        if (aiPlan == null) return null;
        try {
            return objectMapper.readValue(aiPlan.getContent(),
                new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 在响应里附带「学生自己从竞赛中心加入的竞赛」，按学年分组。
     * 只作为响应字段，不写回 ai_plan 的 JSON，避免和 AI 建议混在一起被下一次重规划冲掉。
     */
    private Map<String, Object> withJoined(Long userId, Map<String, Object> plan) {
        Map<String, Object> copy = new LinkedHashMap<>(plan);
        try {
            copy.put("joinedCompetitions", competitionPlanService.joinedByGrade(userId));
        } catch (Exception ignored) {
            // 加入记录读取失败不应影响四年规划本身展示
        }
        return copy;
    }

    @Override
    public Map<String, Object> refreshCompetitions(Long userId, String gradeRaw) {
        String grade = CompetitionPlanService.normalizeGrade(gradeRaw);
        if (grade == null) {
            throw new IllegalArgumentException("请选择要更新的学年（大一 / 大二 / 大三 / 大四）");
        }
        Map<String, Object> plan = loadStoredPlan(userId);
        if (plan == null) {
            throw new BusinessException(404, "请先生成 AI 大学四年规划，再更新竞赛");
        }
        StudentProfile profile = profileMapper.selectOne(
            new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, userId));
        String majorName = profile == null ? "" : resolveMajorName(profile.getMajorId());
        List<String> names = suggestCompetitions(userId, majorName, grade);
        Map<String, Object> year = ensureYearMap(plan, grade);
        year.put("competitions", names);
        savePlan(userId, plan);
        return withJoined(userId, plan);
    }

    @Override
    public Map<String, Object> updateCompetitions(Long userId, String gradeRaw, List<String> competitions) {
        String grade = CompetitionPlanService.normalizeGrade(gradeRaw);
        if (grade == null) {
            throw new IllegalArgumentException("请选择要编辑的学年（大一 / 大二 / 大三 / 大四）");
        }
        Map<String, Object> plan = loadStoredPlan(userId);
        if (plan == null) {
            throw new BusinessException(404, "请先生成 AI 大学四年规划，再编辑竞赛");
        }
        List<String> cleaned = new ArrayList<>();
        if (competitions != null) {
            for (String raw : competitions) {
                if (raw == null) continue;
                String name = raw.trim();
                if (name.isEmpty()) continue;
                if (name.length() > 100) name = name.substring(0, 100);
                if (!cleaned.contains(name)) cleaned.add(name);
            }
        }
        if (cleaned.size() > 8) {
            throw new IllegalArgumentException("每个学年最多保留 8 项竞赛");
        }
        Map<String, Object> year = ensureYearMap(plan, grade);
        year.put("competitions", cleaned);
        savePlan(userId, plan);
        return withJoined(userId, plan);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> ensureYearMap(Map<String, Object> plan, String grade) {
        Object raw = plan.get(grade);
        Map<String, Object> year;
        if (raw instanceof Map) {
            year = (Map<String, Object>) raw;
        } else {
            year = new LinkedHashMap<>();
            year.put("theme", "");
            year.put("goals", new ArrayList<String>());
            year.put("courses", new ArrayList<String>());
            year.put("skills", new ArrayList<String>());
            year.put("competitions", new ArrayList<String>());
            year.put("tips", "");
            plan.put(grade, year);
        }
        return year;
    }

    /**
     * 按专业 + 学年给出竞赛建议：优先让大模型从当前竞赛库里挑，未配置 Key 或返回不合法时
     * 按「专业对口程度 → 是否正在报名 → 难度与年级是否匹配」规则排序取前 4 个。
     */
    List<String> suggestCompetitions(Long userId, String majorName, String grade) {
        List<Competition> all;
        try {
            all = competitionMapper.selectList(new LambdaQueryWrapper<Competition>()
                .orderByAsc(Competition::getRegistrationEnd));
        } catch (Exception e) {
            all = Collections.emptyList();
        }
        if (all == null) all = Collections.emptyList();

        List<Competition> candidates = new ArrayList<>();
        for (Competition c : all) {
            if (c == null || c.getName() == null || c.getName().trim().isEmpty()) continue;
            try {
                CompetitionRegistrationLink.apply(c);
            } catch (Exception ignored) {
            }
            CompetitionMajorMatcher.MatchLevel level = null;
            if (majorName != null && !majorName.trim().isEmpty()) {
                level = CompetitionMajorMatcher.matchLevel(c.getSuitableMajor(), majorName);
                if (level == null) continue; // 与本专业不对口的比赛不进候选
            }
            c.setMatchLevel(level == null ? null : level.name());
            candidates.add(c);
        }
        if (candidates.isEmpty() && majorName != null && !majorName.trim().isEmpty()) {
            // 专业过于冷门、竞赛库里暂无对口项时，退而给不限专业的开放赛事
            for (Competition c : all) {
                if (c == null || c.getName() == null || c.getName().trim().isEmpty()) continue;
                try {
                    CompetitionRegistrationLink.apply(c);
                } catch (Exception ignored) {
                }
                if (CompetitionMajorMatcher.isOpenToAll(c.getSuitableMajor())) {
                    c.setMatchLevel(CompetitionMajorMatcher.MatchLevel.OPEN.name());
                    candidates.add(c);
                }
            }
        }
        candidates.sort((a, b) -> Integer.compare(scoreFor(b, grade), scoreFor(a, grade)));
        List<String> ranked = new ArrayList<>();
        for (Competition c : candidates) {
            String name = c.getName().trim();
            if (!ranked.contains(name)) ranked.add(name);
            if (ranked.size() >= 12) break;
        }
        if (ranked.isEmpty()) return ranked;

        // 1) AI 从候选里挑选（只允许选候选列表里的名字，避免编造不存在的赛事）
        try {
            String systemPrompt = "你是大学生竞赛规划专家。请根据学生的专业与学年，从给定候选竞赛中挑选 3-4 个最适合该学年参加的竞赛。"
                + "只能从候选列表中选择，禁止编造列表外的名称。严格只输出 JSON 字符串数组，例如：[\"竞赛A\",\"竞赛B\"]";
            String userMessage = "专业：" + (majorName == null || majorName.isEmpty() ? "未填写" : majorName)
                + "\n学年：" + CompetitionPlanService.gradeLabel(grade)
                + "\n候选竞赛：" + String.join("；", ranked);
            String resp = aiService.chatForUser(userId, systemPrompt, userMessage);
            List<String> picked = parsePickedNames(resp, ranked);
            if (picked.size() >= 2) {
                return picked;
            }
        } catch (Exception ignored) {
            // 走规则兜底
        }
        // 2) 规则兜底：按得分取前 4 个
        List<String> result = new ArrayList<>();
        for (Competition c : candidates) {
            String name = c.getName().trim();
            if (!result.contains(name)) result.add(name);
            if (result.size() >= 4) break;
        }
        return result;
    }

    private List<String> parsePickedNames(String resp, List<String> allowed) {
        List<String> picked = new ArrayList<>();
        if (resp == null) return picked;
        int s = resp.indexOf("["), e = resp.lastIndexOf("]");
        if (s < 0 || e <= s) return picked;
        try {
            List<String> raw = objectMapper.readValue(resp.substring(s, e + 1),
                new TypeReference<List<String>>() {});
            for (String name : raw) {
                if (name == null) continue;
                String n = name.trim();
                if (allowed.contains(n) && !picked.contains(n)) {
                    picked.add(n);
                }
                if (picked.size() >= 4) break;
            }
        } catch (Exception ignored) {
            // 非法 JSON 视为未选中
        }
        return picked;
    }

    /** 竞赛与学年匹配度打分：对口程度 + 是否正在报名 + 难度是否匹配年级 */
    private int scoreFor(Competition c, String grade) {
        int score = 0;
        String level = c.getMatchLevel();
        if (CompetitionMajorMatcher.MatchLevel.EXACT.name().equals(level)) score += 60;
        else if (CompetitionMajorMatcher.MatchLevel.OPEN.name().equals(level)) score += 30;
        else if (CompetitionMajorMatcher.MatchLevel.RELATED.name().equals(level)) score += 20;

        if (CompetitionRegistrationLink.OPEN.equals(c.getRegistrationStatus())) score += 50;
        else if (CompetitionRegistrationLink.UPCOMING.equals(c.getRegistrationStatus())) score += 10;

        String diff = c.getDifficulty() == null ? "" : c.getDifficulty().toUpperCase();
        if ("freshman".equals(grade)) {
            if ("BEGINNER".equals(diff)) score += 25;
            else if ("ADVANCED".equals(diff)) score -= 10;
        } else if ("sophomore".equals(grade)) {
            if ("BEGINNER".equals(diff) || "INTERMEDIATE".equals(diff)) score += 20;
        } else {
            // 大三 / 大四：进阶与高级赛事更合适
            if ("INTERMEDIATE".equals(diff) || "ADVANCED".equals(diff)) score += 20;
            else if ("BEGINNER".equals(diff)) score -= 10;
        }
        return score;
    }

    private void savePlan(Long userId, Map<String, Object> plan) {
        // 先删除旧规划
        aiPlanMapper.delete(new LambdaQueryWrapper<AiPlan>()
            .eq(AiPlan::getUserId, userId).eq(AiPlan::getPlanType, "FOUR_YEAR"));
        AiPlan aiPlan = new AiPlan();
        aiPlan.setUserId(userId);
        aiPlan.setPlanType("FOUR_YEAR");
        try {
            // joinedCompetitions 是响应期的计算字段，不写回 ai_plan JSON
            Map<String, Object> persisted = new LinkedHashMap<>(plan);
            persisted.remove("joinedCompetitions");
            aiPlan.setContent(objectMapper.writeValueAsString(persisted));
        } catch (Exception ignored) {}
        aiPlan.setStartDate(LocalDate.now());
        aiPlan.setEndDate(LocalDate.now().plusYears(4));
        aiPlan.setStatus("ACTIVE");
        aiPlanMapper.insert(aiPlan);
    }

    private String buildSystemPrompt() {
        return "你是一名大学生成长规划专家。请根据学生信息生成大学四年成长规划。\n" +
               "严格输出JSON格式：\n" +
               "{\n" +
               "  \"overview\": \"总体概述(30字)\",\n" +
               "  \"freshman\": { \"theme\": \"大一主题\", \"goals\": [\"目标1\"], \"courses\": [\"课程1\"], \"skills\": [\"技能1\"], \"competitions\": [\"比赛1\"], \"tips\": \"建议\" },\n" +
               "  \"sophomore\": { \"theme\": \"大二主题\", \"goals\": [], \"courses\": [], \"skills\": [], \"competitions\": [], \"tips\": \"\" },\n" +
               "  \"junior\": { \"theme\": \"大三主题\", \"goals\": [], \"courses\": [], \"skills\": [], \"competitions\": [], \"tips\": \"\" },\n" +
               "  \"senior\": { \"theme\": \"大四主题\", \"goals\": [], \"courses\": [], \"skills\": [], \"competitions\": [], \"tips\": \"\" },\n" +
               "  \"risks\": [\"风险提醒1\",\"风险提醒2\"],\n" +
               "  \"certificates\": [\"推荐证书1\",\"推荐证书2\"]\n" +
               "}\n" +
               "根据学生当前年级，已完成年份标记为completed。结合学生的职业目标(就业/考研/保研/考公)给出具体建议。";
    }

    private String buildUserMessage(StudentProfile p, User u) {
        StringBuilder sb = new StringBuilder();
        sb.append("学生信息：\n");
        sb.append("昵称：").append(u.getNickname()).append("\n");
        sb.append("学校：").append(p.getSchool()).append("\n");
        sb.append("专业：").append(resolveMajorName(p.getMajorId())).append("\n");
        sb.append("年级：").append(p.getGrade()).append("\n");
        sb.append("成绩：").append(p.getGpa()).append("\n");
        // 非计算机专业不要输出编程相关字段，否则会误导规划方向
        if (p.getSkillAssessment() != null && !p.getSkillAssessment().trim().isEmpty()) {
            sb.append("说明：该生为").append(resolveMajorName(p.getMajorId()))
              .append("专业，非计算机方向，请按该专业的特点给出规划。\n");
        } else {
            sb.append("编程基础：").append(p.getProgrammingLevel()).append("\n");
        }
        sb.append("英语水平：").append(p.getEnglishLevel()).append("\n");
        sb.append("兴趣：").append(p.getInterests()).append("\n");
        sb.append("职业目标：").append(p.getCareerGoal()).append("\n");
        return sb.toString();
    }

    private String extractJson(String text) {
        int s = text.indexOf("{"), e = text.lastIndexOf("}");
        return (s >= 0 && e > s) ? text.substring(s, e + 1) : "{}";
    }

    /** 查询专业名称；专业表不可用时回退为「未填写」，避免影响规划生成 */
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

    /**
     * AI 不可用时的兜底规划。
     *
     * 内容按专业方向给出：土木工程的学生不该看到「C语言 / 数据结构 / 蓝桥杯」，
     * 那对他的规划没有任何参考价值。方向划分见 MajorDirection。
     */
    private Map<String, Object> buildFallbackPlan(StudentProfile p) {
        MajorDirection direction = MajorDirection.resolve(resolveMajorName(p.getMajorId()));
        MajorDirection.YearPlan[] years = direction.years();
        String career = (p.getCareerGoal() == null || p.getCareerGoal().isEmpty()) ? "就业" : p.getCareerGoal();

        Map<String, Object> plan = new LinkedHashMap<>();
        plan.put("overview", "这是为你（" + direction.label() + " · " + p.getGrade() + " · 目标" + career
            + "）生成的规划框架。在「API 设置」中配置 Key 后，AI 会结合你的具体基础给出更贴合的版本。");

        plan.put("freshman", toYearMap(years[0]));
        plan.put("sophomore", toYearMap(years[1]));
        plan.put("junior", toYearMap(years[2], careerGoals(career, true)));
        plan.put("senior", toYearMap(years[3], careerGoals(career, false)));
        plan.put("risks", direction.risks());
        plan.put("certificates", direction.certificates());
        return plan;
    }

    /** 按职业目标给大三 / 大四追加几条更有针对性的目标 */
    private List<String> careerGoals(String career, boolean junior) {
        if ("考研".equals(career) || "保研".equals(career)) {
            return junior ? Arrays.asList("确定目标院校与导师", "开始系统复习")
                          : Arrays.asList("完成考研 / 保研", "准备复试");
        }
        if ("考公".equals(career)) {
            return junior ? Arrays.asList("开始行测与申论学习")
                          : Arrays.asList("参加国考 / 省考");
        }
        if ("创业".equals(career)) {
            return junior ? Arrays.asList("验证商业想法，做小范围尝试")
                          : Arrays.asList("推进项目落地");
        }
        return junior ? Arrays.asList("争取一份对口实习", "提前准备秋招")
                      : Arrays.asList("完成秋招签约");
    }

    private Map<String, Object> toYearMap(MajorDirection.YearPlan year) {
        return toYearMap(year, Collections.<String>emptyList());
    }

    private Map<String, Object> toYearMap(MajorDirection.YearPlan year, List<String> extraGoals) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("theme", year.theme);
        List<String> goals = new ArrayList<>(year.goals);
        goals.addAll(extraGoals);
        map.put("goals", goals);
        map.put("courses", year.courses);
        map.put("skills", year.skills);
        map.put("competitions", year.competitions);
        map.put("tips", year.tips);
        return map;
    }
}