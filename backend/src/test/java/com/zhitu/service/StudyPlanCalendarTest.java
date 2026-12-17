package com.zhitu.service;

import com.zhitu.ai.AIService;
import com.zhitu.entity.Course;
import com.zhitu.entity.StudyCheckin;
import com.zhitu.entity.StudyPlan;
import com.zhitu.mapper.CourseMapper;
import com.zhitu.mapper.LearningRecordMapper;
import com.zhitu.mapper.MajorMapper;
import com.zhitu.mapper.StudentProfileMapper;
import com.zhitu.mapper.StudyCheckinMapper;
import com.zhitu.mapper.StudyPlanMapper;
import com.zhitu.service.impl.StudyPlanServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 学习打卡日历 + 学生自己规划每日学习计划。
 *
 * 反馈原文：打卡流水太长，要翻很久才能看到今日学习计划；记录应当做成日历形式，
 * 点某一天再看当天详情；今日学习计划应允许学生自己规划（也可以继续用 AI 的）。
 * 这里校验：月历按天聚合打卡与计划；学生自建计划 source=SELF 且只能改 / 删自己的；
 * 过去的日期不允许再补计划。
 */
class StudyPlanCalendarTest {

    private StudyPlanMapper planMapper;
    private StudyCheckinMapper checkinMapper;
    private CourseMapper courseMapper;
    private StudyPlanServiceImpl service;

    @BeforeEach
    void setUp() {
        planMapper = mock(StudyPlanMapper.class);
        checkinMapper = mock(StudyCheckinMapper.class);
        courseMapper = mock(CourseMapper.class);
        service = new StudyPlanServiceImpl(
            planMapper, mock(LearningRecordMapper.class), checkinMapper, courseMapper,
            mock(StudentProfileMapper.class), mock(MajorMapper.class), mock(AIService.class));
        when(planMapper.insert(any(StudyPlan.class))).thenReturn(1);
    }

    private StudyCheckin checkin(long id, long courseId, String content, int minutes, LocalDateTime time) {
        StudyCheckin c = new StudyCheckin();
        c.setId(id);
        c.setUserId(1L);
        c.setCourseId(courseId);
        c.setContent(content);
        c.setMinutes(minutes);
        c.setCreatedAt(time);
        return c;
    }

    private StudyPlan plan(long id, String date, String content, String source) {
        StudyPlan p = new StudyPlan();
        p.setId(id);
        p.setUserId(1L);
        p.setPlanDate(LocalDate.parse(date));
        p.setContent(content);
        p.setIsCompleted(0);
        p.setSource(source);
        return p;
    }

    @Test
    @SuppressWarnings("unchecked")
    void calendarGroupsCheckinsAndPlansByDay() {
        when(checkinMapper.selectList(any())).thenReturn(Collections.singletonList(
            checkin(1L, 7L, "复习链表", 45, LocalDateTime.of(2026, 12, 18, 9, 30))));
        when(planMapper.selectList(any())).thenReturn(Arrays.asList(
            plan(11L, "2026-12-18", "完成链表三道题", "AI"),
            plan(12L, "2026-12-19", "自己安排：复习概率论", "SELF")));
        Course course = new Course();
        course.setId(7L);
        course.setName("数据结构");
        when(courseMapper.selectBatchIds(any())).thenReturn(Collections.singletonList(course));

        Map<String, Object> cal = service.getCalendar(1L, 2026, 12);

        assertEquals(2026, cal.get("year"));
        assertEquals(12, cal.get("month"));
        Map<String, Map<String, Object>> days = (Map<String, Map<String, Object>>) cal.get("days");
        assertNotNull(days.get("2026-12-18"));
        assertNotNull(days.get("2026-12-19"));

        Map<String, Object> d18 = days.get("2026-12-18");
        assertEquals(45, d18.get("minutes"));
        assertEquals(1, d18.get("checkinCount"));
        List<Map<String, Object>> d18Checkins = (List<Map<String, Object>>) d18.get("checkins");
        assertEquals("数据结构", d18Checkins.get(0).get("courseName"));
        assertEquals("09:30", d18Checkins.get(0).get("clock"));
        List<Map<String, Object>> d18Plans = (List<Map<String, Object>>) d18.get("plans");
        assertEquals("完成链表三道题", d18Plans.get(0).get("content"));
        assertEquals("AI", d18Plans.get(0).get("source"));

        // 只有计划没有打卡的那天也要出现在日历上，且时长为 0
        Map<String, Object> d19 = days.get("2026-12-19");
        assertEquals(0, d19.get("minutes"));
        assertEquals("SELF", ((List<Map<String, Object>>) d19.get("plans")).get(0).get("source"));
        assertEquals(45, cal.get("monthMinutes"));
        assertEquals(1, cal.get("monthCheckins"));
    }

    @Test
    void addPlanItemCreatesSelfSourcedPlanForToday() {
        Map<String, Object> item = service.addPlanItem(1L, LocalDate.now().toString(), "  自己安排：整理错题  ");

        ArgumentCaptor<StudyPlan> captor = ArgumentCaptor.forClass(StudyPlan.class);
        verify(planMapper).insert(captor.capture());
        StudyPlan saved = captor.getValue();
        assertEquals(1L, saved.getUserId().longValue());
        assertEquals(LocalDate.now(), saved.getPlanDate());
        assertEquals("自己安排：整理错题", saved.getContent());
        assertEquals("SELF", saved.getSource());
        assertEquals(0, saved.getIsCompleted().intValue());
        assertEquals("SELF", item.get("source"));
        assertEquals("自己安排：整理错题", item.get("content"));
    }

    @Test
    void addPlanItemRejectsBlankContentAndPastDate() {
        assertThrows(IllegalArgumentException.class,
            () -> service.addPlanItem(1L, LocalDate.now().toString(), "   "));
        assertThrows(IllegalArgumentException.class,
            () -> service.addPlanItem(1L, LocalDate.now().minusDays(1).toString(), "补昨天的计划"));
        assertThrows(IllegalArgumentException.class,
            () -> service.addPlanItem(1L, "2026/12/18", "日期格式不对"));
        verify(planMapper, never()).insert(any(StudyPlan.class));
    }

    @Test
    void updatePlanItemOnlyAllowsOwner() {
        StudyPlan others = plan(5L, "2026-12-18", "别人的计划", "SELF");
        others.setUserId(2L);
        when(planMapper.selectById(5L)).thenReturn(others);

        assertEquals(null, service.updatePlanItem(1L, 5L, "改成我的", null));
        verify(planMapper, never()).updateById(any(StudyPlan.class));

        StudyPlan mine = plan(6L, "2026-12-18", "今日任务", "AI");
        when(planMapper.selectById(6L)).thenReturn(mine);
        Map<String, Object> updated = service.updatePlanItem(1L, 6L, "改成自己的版本", true);
        assertEquals("改成自己的版本", updated.get("content"));
        assertEquals(true, updated.get("completed"));
        assertEquals(1, mine.getIsCompleted().intValue());
        verify(planMapper).updateById(mine);
    }

    @Test
    void deletePlanItemOnlyAllowsOwner() {
        StudyPlan others = plan(8L, "2026-12-18", "别人的计划", "SELF");
        others.setUserId(2L);
        when(planMapper.selectById(8L)).thenReturn(others);
        assertFalse(service.deletePlanItem(1L, 8L));
        verify(planMapper, never()).deleteById(any(Long.class));

        StudyPlan mine = plan(9L, "2026-12-18", "我的计划", "SELF");
        when(planMapper.selectById(9L)).thenReturn(mine);
        assertTrue(service.deletePlanItem(1L, 9L));
        verify(planMapper).deleteById(9L);
    }
}
