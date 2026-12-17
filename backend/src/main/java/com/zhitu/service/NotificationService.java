package com.zhitu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhitu.ai.CompetitionMajorMatcher;
import com.zhitu.entity.Competition;
import com.zhitu.entity.Course;
import com.zhitu.entity.Major;
import com.zhitu.entity.Notification;
import com.zhitu.entity.StudentProfile;
import com.zhitu.entity.StudyPlan;
import com.zhitu.mapper.CompetitionMapper;
import com.zhitu.mapper.CourseMapper;
import com.zhitu.mapper.MajorMapper;
import com.zhitu.mapper.NotificationMapper;
import com.zhitu.mapper.StudentProfileMapper;
import com.zhitu.mapper.StudyPlanMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 站内通知的生成服务。
 *
 * <p>为什么不再用写死的种子通知：演示账号原先在 data-h2.sql 里写死了三条
 * 「蓝桥杯 / 算法能力 / 数据结构」的通知，任何专业的学生（或者换到物理专业的
 * 演示账号）都会看到与计算机相关的通知，和「专业相关性」矛盾。现在通知一律
 * 按当前用户的专业动态生成：
 * <ul>
 *   <li>竞赛通知 —— 只取与当前专业对口的竞赛（精确对口优先，其次同方向相关），
 *       不再推送不限专业或其它方向的赛事；</li>
 *   <li>学习计划通知 —— 优先引用学习计划里实际出现的本专业课程名，
 *       否则取本专业第一门专业课；</li>
 *   <li>画像通知 —— 文案只提专业名，不再出现「算法能力」这类计算机专属维度。</li>
 * </ul>
 */
@Service
public class NotificationService {

    public static final String TITLE_PORTRAIT = "AI 画像已更新";
    public static final String TITLE_STUDY_PLAN = "本周学习计划已生成";

    private final NotificationMapper notificationMapper;
    private final StudentProfileMapper profileMapper;
    private final MajorMapper majorMapper;
    private final CompetitionMapper competitionMapper;
    private final CourseMapper courseMapper;
    private final StudyPlanMapper studyPlanMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public NotificationService(NotificationMapper notificationMapper,
                               StudentProfileMapper profileMapper,
                               MajorMapper majorMapper,
                               CompetitionMapper competitionMapper,
                               CourseMapper courseMapper,
                               StudyPlanMapper studyPlanMapper) {
        this.notificationMapper = notificationMapper;
        this.profileMapper = profileMapper;
        this.majorMapper = majorMapper;
        this.competitionMapper = competitionMapper;
        this.courseMapper = courseMapper;
        this.studyPlanMapper = studyPlanMapper;
    }

    /**
     * 幂等地为当前用户补齐通知：已存在的不重复插入，缺少的按当前专业生成。
     * 用户刚换过专业时通知已被清空，下一次打开通知面板 / 轮询未读数就会重建
     * 与「新专业」相关的通知。
     */
    public void ensureForUser(Long userId) {
        try {
            StudentProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, userId));
            if (profile == null) {
                return;
            }
            String majorName = resolveMajorName(profile.getMajorId());
            if (majorName.isEmpty()) {
                return;
            }

            List<Notification> existing = notificationMapper.selectList(
                new LambdaQueryWrapper<Notification>().eq(Notification::getUserId, userId));
            if (existing == null) {
                existing = new ArrayList<>();
            }
            Set<String> titles = new HashSet<>();
            boolean hasCompetitionNotice = false;
            for (Notification n : existing) {
                if (n == null || n.getTitle() == null) continue;
                titles.add(n.getTitle());
                if (isCompetitionTitle(n.getTitle())) {
                    hasCompetitionNotice = true;
                }
            }

            // 1) 专业对口竞赛提醒
            if (!hasCompetitionNotice) {
                Competition matched = pickCompetition(majorName);
                if (matched != null) {
                    insert(userId, competitionTitle(matched), competitionContent(matched, majorName));
                }
            }

            // 2) 学习计划通知
            if (!titles.contains(TITLE_STUDY_PLAN)) {
                List<StudyPlan> plans = listCurrentPlans(userId);
                if (!plans.isEmpty()) {
                    List<String> contents = new ArrayList<>();
                    for (StudyPlan p : plans) {
                        contents.add(p.getContent() == null ? "" : p.getContent());
                    }
                    insert(userId, TITLE_STUDY_PLAN,
                        planContent(majorName, profile.getMajorId(), plans.size(), contents));
                }
            }

            // 3) 画像通知（已生成过画像才提示）
            if (!titles.contains(TITLE_PORTRAIT) && hasText(profile.getAiPortrait())) {
                insert(userId, TITLE_PORTRAIT,
                    portraitContent(majorName, parseMap(profile.getAiPortrait())));
            }
        } catch (Exception ignored) {
            // 通知属于增值信息，生成失败不能影响通知列表、未读数等主流程
        }
    }

    /** 画像刚生成：替换旧的「AI 画像已更新」通知，文案只提专业名与综合得分 */
    public void notifyPortraitUpdated(Long userId, Map<String, Object> portrait) {
        try {
            StudentProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, userId));
            if (profile == null) {
                return;
            }
            String majorName = resolveMajorName(profile.getMajorId());
            if (majorName.isEmpty()) {
                return;
            }
            replace(userId, TITLE_PORTRAIT, portraitContent(majorName, portrait));
        } catch (Exception ignored) {
        }
    }

    /** 学习计划刚生成：按计划里实际出现的本专业课程名更新通知 */
    public void notifyStudyPlanGenerated(Long userId, List<Map<String, Object>> plans) {
        try {
            if (plans == null || plans.isEmpty()) {
                return;
            }
            StudentProfile profile = profileMapper.selectOne(
                new LambdaQueryWrapper<StudentProfile>().eq(StudentProfile::getUserId, userId));
            if (profile == null) {
                return;
            }
            String majorName = resolveMajorName(profile.getMajorId());
            if (majorName.isEmpty()) {
                return;
            }
            List<String> contents = new ArrayList<>();
            for (Map<String, Object> p : plans) {
                if (p == null) continue;
                Object content = p.get("content");
                if (content == null) content = p.get("task");
                contents.add(content == null ? "" : String.valueOf(content));
            }
            replace(userId, TITLE_STUDY_PLAN,
                planContent(majorName, profile.getMajorId(), plans.size(), contents));
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------
    // 竞赛通知
    // ------------------------------------------------------------------

    /**
     * 选出与当前专业最相关、且仍在报名期内的竞赛：
     * 精确对口（suitable_major 里列出了该专业）优先，其次同方向相关，
     * 不选「不限专业」的泛主题赛事；完全没有对口赛事时返回 null（宁可不提醒）。
     */
    Competition pickCompetition(String majorName) {
        List<Competition> all;
        try {
            all = competitionMapper.selectList(new LambdaQueryWrapper<Competition>());
        } catch (Exception e) {
            return null;
        }
        if (all == null || all.isEmpty()) {
            return null;
        }
        LocalDate today = LocalDate.now();
        Competition best = null;
        int bestRank = Integer.MAX_VALUE;
        LocalDate bestEnd = null;
        for (Competition c : all) {
            if (c == null || c.getRegistrationEnd() == null) continue;
            if (c.getRegistrationEnd().isBefore(today)) continue;
            CompetitionMajorMatcher.MatchLevel level =
                CompetitionMajorMatcher.matchLevel(c.getSuitableMajor(), majorName);
            int rank;
            if (level == CompetitionMajorMatcher.MatchLevel.EXACT) {
                rank = 0;
            } else if (level == CompetitionMajorMatcher.MatchLevel.RELATED) {
                rank = 1;
            } else {
                // OPEN（不限专业）与 null（完全不对口）都不进入通知，保证相关性
                continue;
            }
            if (rank < bestRank || (rank == bestRank && (bestEnd == null || c.getRegistrationEnd().isBefore(bestEnd)))) {
                best = c;
                bestRank = rank;
                bestEnd = c.getRegistrationEnd();
            }
        }
        return best;
    }

    String competitionTitle(Competition c) {
        String name = c.getName() == null ? "" : c.getName().trim();
        if (name.length() > 20) {
            name = name.substring(0, 20) + "…";
        }
        return "「" + name + "」报名即将截止";
    }

    String competitionContent(Competition c, String majorName) {
        LocalDate today = LocalDate.now();
        String name = c.getName() == null ? "" : c.getName();
        String when;
        if (c.getRegistrationStart() != null && today.isBefore(c.getRegistrationStart())) {
            long startIn = ChronoUnit.DAYS.between(today, c.getRegistrationStart());
            when = "将于 " + startIn + " 天后开始报名";
        } else {
            long days = ChronoUnit.DAYS.between(today, c.getRegistrationEnd());
            when = days <= 0 ? "将于今天截止报名" : "报名将于 " + days + " 天后截止";
        }
        return "你关注的「" + name + "」与你的「" + majorName + "」专业对口，" + when + "，建议尽快完成报名并开始备赛。";
    }

    boolean isCompetitionTitle(String title) {
        return title != null && title.contains("报名");
    }

    // ------------------------------------------------------------------
    // 学习计划通知
    // ------------------------------------------------------------------

    private List<StudyPlan> listCurrentPlans(Long userId) {
        try {
            List<StudyPlan> plans = studyPlanMapper.selectList(new LambdaQueryWrapper<StudyPlan>()
                .eq(StudyPlan::getUserId, userId)
                .ge(StudyPlan::getPlanDate, LocalDate.now())
                .orderByAsc(StudyPlan::getPlanDate));
            return plans == null ? new ArrayList<>() : plans;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    String planContent(String majorName, Long majorId, int days, List<String> contents) {
        String focus = pickFocusCourse(majorId, contents);
        StringBuilder sb = new StringBuilder();
        sb.append("AI 根据你「").append(majorName).append("」专业的课程进度生成了 ")
          .append(days).append(" 天学习计划");
        if (hasText(focus)) {
            sb.append("，当前优先科目为「").append(focus).append("」");
        }
        sb.append("。");
        return sb.toString();
    }

    /**
     * 学习计划里的「优先科目」：
     * 先看计划文本里提到的本专业课程（出现次数最多的那门），
     * 没有提到就取本专业 sort_order 最靠前的专业课。
     */
    String pickFocusCourse(Long majorId, List<String> contents) {
        List<Course> courses = listMajorCourses(majorId);
        List<String> professional = new ArrayList<>();
        for (Course c : courses) {
            if (c == null || !hasText(c.getName())) continue;
            if (isGeneralCourse(c.getCategory())) continue;
            if (!professional.contains(c.getName())) {
                professional.add(c.getName());
            }
        }
        String best = null;
        int bestCount = 0;
        for (String name : professional) {
            int count = 0;
            for (String text : contents) {
                if (text == null || text.isEmpty()) continue;
                int from = 0;
                while (true) {
                    int idx = text.indexOf(name, from);
                    if (idx < 0) break;
                    count++;
                    from = idx + name.length();
                }
            }
            if (count > bestCount) {
                bestCount = count;
                best = name;
            }
        }
        if (best != null) {
            return best;
        }
        return professional.isEmpty() ? null : professional.get(0);
    }

    private List<Course> listMajorCourses(Long majorId) {
        if (majorId == null) return new ArrayList<>();
        try {
            List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .eq(Course::getMajorId, majorId)
                .orderByAsc(Course::getSortOrder));
            return courses == null ? new ArrayList<>() : courses;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** 通识必修 / 通识选修 / 综合实践 不算专业课 */
    private boolean isGeneralCourse(String category) {
        if (category == null) return false;
        String c = category.trim();
        return c.startsWith("通识") || "综合实践".equals(c);
    }

    // ------------------------------------------------------------------
    // 画像通知
    // ------------------------------------------------------------------

    String portraitContent(String majorName, Map<String, Object> portrait) {
        StringBuilder sb = new StringBuilder();
        sb.append("系统已根据你「").append(majorName).append("」专业的最新学习记录更新了学生画像");
        Integer overall = readOverall(portrait);
        if (overall != null) {
            sb.append("，综合得分 ").append(overall).append(" 分");
        }
        sb.append("，可前往首页查看能力雷达与提升建议。");
        return sb.toString();
    }

    private Integer readOverall(Map<String, Object> portrait) {
        if (portrait == null) return null;
        Object scores = portrait.get("scores");
        if (!(scores instanceof Map)) return null;
        Object overall = ((Map<?, ?>) scores).get("overall");
        if (overall instanceof Number) {
            return ((Number) overall).intValue();
        }
        if (overall != null) {
            try {
                return Integer.parseInt(String.valueOf(overall).trim());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 工具方法
    // ------------------------------------------------------------------

    private void insert(Long userId, String title, String content) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setTitle(title);
        n.setContent(content);
        n.setIsRead(false);
        notificationMapper.insert(n);
    }

    /** 同一标题只保留最新一条，避免反复生成导致通知列表堆积 */
    private void replace(Long userId, String title, String content) {
        try {
            notificationMapper.delete(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getTitle, title));
        } catch (Exception ignored) {
        }
        insert(userId, title, content);
    }

    private String resolveMajorName(Long majorId) {
        if (majorId == null) return "";
        try {
            Major major = majorMapper.selectById(majorId);
            return major == null || major.getName() == null ? "" : major.getName();
        } catch (Exception e) {
            return "";
        }
    }

    private Map<String, Object> parseMap(String json) {
        if (!hasText(json)) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return null;
        }
    }

    private boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
