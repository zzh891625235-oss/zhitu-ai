package com.zhitu.service;

import com.zhitu.entity.Competition;
import com.zhitu.entity.CompetitionPlan;
import com.zhitu.exception.BusinessException;
import com.zhitu.mapper.CompetitionMapper;
import com.zhitu.mapper.CompetitionPlanMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 竞赛「加入计划」必须按学年归档到四年规划。
 *
 * 反馈原文：点了加入计划后不知道出现在哪里了；应当点开后选大一 / 大二 / 大三 / 大四，
 * 选好后该竞赛出现在 AI 成长规划对应学年里。
 */
class CompetitionPlanServiceTest {

    private CompetitionPlanMapper planMapper;
    private CompetitionMapper competitionMapper;
    private CompetitionPlanService service;

    @BeforeEach
    void setUp() {
        planMapper = mock(CompetitionPlanMapper.class);
        competitionMapper = mock(CompetitionMapper.class);
        service = new CompetitionPlanService(planMapper, competitionMapper);
        when(planMapper.insert(any(CompetitionPlan.class))).thenReturn(1);
        when(planMapper.selectList(any())).thenReturn(new ArrayList<CompetitionPlan>());
    }

    private Competition comp(long id, String name) {
        Competition c = new Competition();
        c.setId(id);
        c.setName(name);
        c.setType("程序设计");
        c.setDifficulty("BEGINNER");
        return c;
    }

    @Test
    void normalizeGradeAcceptsChineseAndEnglishKeys() {
        assertEquals("freshman", CompetitionPlanService.normalizeGrade("大一"));
        assertEquals("sophomore", CompetitionPlanService.normalizeGrade("大二"));
        assertEquals("junior", CompetitionPlanService.normalizeGrade("JUNIOR"));
        assertEquals("senior", CompetitionPlanService.normalizeGrade(" 大四 "));
        assertNull(CompetitionPlanService.normalizeGrade("研一"));
        assertNull(CompetitionPlanService.normalizeGrade(null));
        assertEquals("大三", CompetitionPlanService.gradeLabel("junior"));
    }

    @Test
    void joinInsertsCompetitionUnderChosenGrade() {
        when(competitionMapper.selectById(10L)).thenReturn(comp(10L, "中国大学生物理学术竞赛"));
        when(planMapper.selectOne(any())).thenReturn(null);

        service.join(1L, 10L, "大二");

        ArgumentCaptor<CompetitionPlan> captor = ArgumentCaptor.forClass(CompetitionPlan.class);
        verify(planMapper).insert(captor.capture());
        CompetitionPlan saved = captor.getValue();
        assertEquals(1L, saved.getUserId().longValue());
        assertEquals(10L, saved.getCompetitionId().longValue());
        assertEquals("中国大学生物理学术竞赛", saved.getCompetitionName());
        assertEquals("sophomore", saved.getGrade());
    }

    @Test
    void joinAgainMovesCompetitionToNewGradeWithoutDuplicate() {
        CompetitionPlan existing = new CompetitionPlan();
        existing.setId(3L);
        existing.setUserId(1L);
        existing.setCompetitionId(10L);
        existing.setCompetitionName("中国大学生物理学术竞赛");
        existing.setGrade("freshman");
        when(competitionMapper.selectById(10L)).thenReturn(comp(10L, "中国大学生物理学术竞赛"));
        when(planMapper.selectOne(any())).thenReturn(existing);

        service.join(1L, 10L, "大三");

        assertEquals("junior", existing.getGrade());
        verify(planMapper).updateById(existing);
        verify(planMapper, never()).insert(any(CompetitionPlan.class));
    }

    @Test
    void joinRejectsMissingGradeAndUnknownCompetition() {
        assertThrows(IllegalArgumentException.class, () -> service.join(1L, 10L, "研一"));
        assertThrows(IllegalArgumentException.class, () -> service.join(1L, null, "大一"));

        when(competitionMapper.selectById(99L)).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class, () -> service.join(1L, 99L, "大一"));
        assertEquals(404, ex.getCode());
    }

    @Test
    void removeReturnsFalseWhenNothingDeleted() {
        when(planMapper.delete(any())).thenReturn(1);
        assertTrue(service.remove(1L, 10L));
        when(planMapper.delete(any())).thenReturn(0);
        assertFalse(service.remove(1L, 11L));
        assertFalse(service.remove(1L, null));
    }

    @Test
    @SuppressWarnings("unchecked")
    void listMineAndJoinedByGradeSortByGradeWithLiveCompetitionInfo() {
        CompetitionPlan p1 = new CompetitionPlan();
        p1.setId(1L);
        p1.setUserId(1L);
        p1.setCompetitionId(10L);
        p1.setGrade("junior");
        p1.setCompetitionName("高年级比赛");
        CompetitionPlan p2 = new CompetitionPlan();
        p2.setId(2L);
        p2.setUserId(1L);
        p2.setCompetitionId(11L);
        p2.setGrade("freshman");
        p2.setCompetitionName("低年级比赛");
        when(planMapper.selectList(any())).thenReturn(Arrays.asList(p1, p2));
        when(competitionMapper.selectBatchIds(any())).thenReturn(Arrays.asList(
            comp(10L, "高年级比赛"), comp(11L, "低年级比赛")));

        List<Map<String, Object>> mine = service.listMine(1L);
        assertEquals(2, mine.size());
        // 大一排在大三前面
        assertEquals("freshman", mine.get(0).get("grade"));
        assertEquals("大一", mine.get(0).get("gradeLabel"));
        assertEquals("低年级比赛", mine.get(0).get("name"));

        Map<String, List<Map<String, Object>>> grouped = service.joinedByGrade(1L);
        assertEquals(4, grouped.size());
        assertEquals(1, grouped.get("freshman").size());
        assertEquals(0, grouped.get("sophomore").size());
        assertEquals(1, grouped.get("junior").size());
        assertEquals(0, grouped.get("senior").size());
    }
}
