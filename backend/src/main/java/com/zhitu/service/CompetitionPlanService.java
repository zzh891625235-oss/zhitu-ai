package com.zhitu.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhitu.ai.CompetitionRegistrationLink;
import com.zhitu.entity.Competition;
import com.zhitu.entity.CompetitionPlan;
import com.zhitu.exception.BusinessException;
import com.zhitu.mapper.CompetitionMapper;
import com.zhitu.mapper.CompetitionPlanMapper;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 「竞赛加入四年规划」服务。
 *
 * <p>学生在竞赛中心点「加入计划」时先选好放在大一 / 大二 / 大三 / 大四哪一年，
 * 加入后立刻出现在「AI 大学四年规划」对应学年的竞赛栏里，不会再出现
 * 「点了加入计划但不知道加到哪里去了」的情况。
 *
 * <p>手动加入的竞赛单独存 competition_plan 表，不与 AI 生成的竞赛建议混在一起：
 * AI 建议可以随竞赛库每年更新，手动加入的属于学生自己的决定，重新规划时不会被冲掉；
 * 换专业时随其它衍生数据一起清空。
 */
@Service
public class CompetitionPlanService {

    public static final String[] GRADE_KEYS = {"freshman", "sophomore", "junior", "senior"};
    public static final String[] GRADE_LABELS = {"大一", "大二", "大三", "大四"};

    private final CompetitionPlanMapper competitionPlanMapper;
    private final CompetitionMapper competitionMapper;

    public CompetitionPlanService(CompetitionPlanMapper competitionPlanMapper,
                                  CompetitionMapper competitionMapper) {
        this.competitionPlanMapper = competitionPlanMapper;
        this.competitionMapper = competitionMapper;
    }

    /** 把「大一 / 大二 / 大三 / 大四」或 freshman… 统一成英文 key；无法识别返回 null */
    public static String normalizeGrade(String raw) {
        if (raw == null) return null;
        String g = raw.trim();
        for (int i = 0; i < GRADE_KEYS.length; i++) {
            if (GRADE_KEYS[i].equalsIgnoreCase(g) || GRADE_LABELS[i].equals(g)) {
                return GRADE_KEYS[i];
            }
        }
        return null;
    }

    public static String gradeLabel(String key) {
        for (int i = 0; i < GRADE_KEYS.length; i++) {
            if (GRADE_KEYS[i].equals(key)) return GRADE_LABELS[i];
        }
        return "";
    }

    /** 学生自己加入的全部竞赛（含所属学年与实时报名状态），按学年顺序排列 */
    public List<Map<String, Object>> listMine(Long userId) {
        List<CompetitionPlan> rows = competitionPlanMapper.selectList(
            new LambdaQueryWrapper<CompetitionPlan>()
                .eq(CompetitionPlan::getUserId, userId)
                .orderByAsc(CompetitionPlan::getId));
        List<Map<String, Object>> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        Set<Long> compIds = new HashSet<>();
        for (CompetitionPlan r : rows) {
            if (r.getCompetitionId() != null) compIds.add(r.getCompetitionId());
        }
        Map<Long, Competition> comps = new HashMap<>();
        if (!compIds.isEmpty()) {
            try {
                for (Competition c : competitionMapper.selectBatchIds(compIds)) {
                    CompetitionRegistrationLink.apply(c);
                    comps.put(c.getId(), c);
                }
            } catch (Exception ignored) {
                // 竞赛表异常时仍然返回已加入记录（名称用快照），不让列表直接报错
            }
        }
        for (CompetitionPlan r : rows) {
            Competition c = comps.get(r.getCompetitionId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("competitionId", r.getCompetitionId());
            item.put("name", c != null && c.getName() != null ? c.getName() : r.getCompetitionName());
            item.put("grade", r.getGrade());
            item.put("gradeLabel", gradeLabel(r.getGrade()));
            item.put("type", c == null ? "" : c.getType());
            item.put("difficulty", c == null ? "" : c.getDifficulty());
            item.put("registrationStart", c == null || c.getRegistrationStart() == null ? "" : c.getRegistrationStart().toString());
            item.put("registrationEnd", c == null || c.getRegistrationEnd() == null ? "" : c.getRegistrationEnd().toString());
            item.put("officialUrl", c == null ? "" : c.getOfficialUrl());
            item.put("registrationUrl", c == null ? "" : c.getRegistrationUrl());
            item.put("registrationStatus", c == null ? "" : c.getRegistrationStatus());
            item.put("registrationAction", c == null ? "" : c.getRegistrationAction());
            item.put("registrationLabel", c == null ? "" : c.getRegistrationLabel());
            result.add(item);
        }
        // 按大一 → 大四排序，同一年级内保持加入先后
        result.sort((a, b) -> {
            int ga = gradeIndex(String.valueOf(a.get("grade")));
            int gb = gradeIndex(String.valueOf(b.get("grade")));
            if (ga != gb) return ga - gb;
            long ia = a.get("id") instanceof Number ? ((Number) a.get("id")).longValue() : 0;
            long ib = b.get("id") instanceof Number ? ((Number) b.get("id")).longValue() : 0;
            return Long.compare(ia, ib);
        });
        return result;
    }

    private int gradeIndex(String key) {
        for (int i = 0; i < GRADE_KEYS.length; i++) {
            if (GRADE_KEYS[i].equals(key)) return i;
        }
        return GRADE_KEYS.length;
    }

    /**
     * 把竞赛加入指定学年。同一竞赛重复加入视为「改到另一个学年」，不会出现两条。
     * @return 加入后的完整列表
     */
    public List<Map<String, Object>> join(Long userId, Long competitionId, String gradeRaw) {
        String grade = normalizeGrade(gradeRaw);
        if (grade == null) {
            throw new IllegalArgumentException("请选择要加入的学年（大一 / 大二 / 大三 / 大四）");
        }
        if (competitionId == null) {
            throw new IllegalArgumentException("缺少竞赛编号");
        }
        Competition c = competitionMapper.selectById(competitionId);
        if (c == null) {
            throw new BusinessException(404, "竞赛不存在或已下线");
        }
        CompetitionPlan existing = competitionPlanMapper.selectOne(
            new LambdaQueryWrapper<CompetitionPlan>()
                .eq(CompetitionPlan::getUserId, userId)
                .eq(CompetitionPlan::getCompetitionId, competitionId)
                .last("LIMIT 1"));
        if (existing != null) {
            existing.setGrade(grade);
            existing.setCompetitionName(c.getName());
            competitionPlanMapper.updateById(existing);
        } else {
            CompetitionPlan row = new CompetitionPlan();
            row.setUserId(userId);
            row.setCompetitionId(competitionId);
            row.setCompetitionName(c.getName());
            row.setGrade(grade);
            competitionPlanMapper.insert(row);
        }
        return listMine(userId);
    }

    /** 移出计划；返回 false 表示原本就没有这条记录 */
    public boolean remove(Long userId, Long competitionId) {
        if (competitionId == null) return false;
        int rows = competitionPlanMapper.delete(new LambdaQueryWrapper<CompetitionPlan>()
            .eq(CompetitionPlan::getUserId, userId)
            .eq(CompetitionPlan::getCompetitionId, competitionId));
        return rows > 0;
    }

    /** 按学年分组，四个 key 始终存在（没有则为空数组），供四年规划页合并展示 */
    public Map<String, List<Map<String, Object>>> joinedByGrade(Long userId) {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (String key : GRADE_KEYS) {
            grouped.put(key, new ArrayList<Map<String, Object>>());
        }
        for (Map<String, Object> item : listMine(userId)) {
            String grade = String.valueOf(item.get("grade"));
            List<Map<String, Object>> list = grouped.get(grade);
            if (list != null) list.add(item);
        }
        return grouped;
    }
}
