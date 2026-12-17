package com.zhitu.service;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 站内通知必须跟当前专业相关。
 *
 * 真实故障：通知原先由 data-h2.sql 写死三条「蓝桥杯 / 算法能力 / 数据结构」，
 * 应用物理学专业的演示账号也看到计算机通知。现在通知按当前专业动态生成，
 * 这里校验：物理专业不会收到计算机竞赛 / 计算机课程的通知。
 */
class NotificationServiceRelevanceTest {

    private NotificationMapper notificationMapper;
    private StudentProfileMapper profileMapper;
    private MajorMapper majorMapper;
    private CompetitionMapper competitionMapper;
    private CourseMapper courseMapper;
    private StudyPlanMapper studyPlanMapper;
    private NotificationService service;

    private static final long USER_ID = 1L;
    private static final long MAJOR_PHYSICS = 52L;

    @BeforeEach
    void setUp() {
        notificationMapper = mock(NotificationMapper.class);
        profileMapper = mock(StudentProfileMapper.class);
        majorMapper = mock(MajorMapper.class);
        competitionMapper = mock(CompetitionMapper.class);
        courseMapper = mock(CourseMapper.class);
        studyPlanMapper = mock(StudyPlanMapper.class);
        service = new NotificationService(notificationMapper, profileMapper, majorMapper,
            competitionMapper, courseMapper, studyPlanMapper);

        when(notificationMapper.selectList(any())).thenReturn(new ArrayList<>());
        when(notificationMapper.insert(any(Notification.class))).thenReturn(1);
    }

    private StudentProfile physicsProfile(String portrait) {
        StudentProfile p = new StudentProfile();
        p.setUserId(USER_ID);
        p.setMajorId(MAJOR_PHYSICS);
        p.setAiPortrait(portrait);
        return p;
    }

    private Competition competition(long id, String name, String suitableMajors, int endInDays) {
        Competition c = new Competition();
        c.setId(id);
        c.setName(name);
        c.setSuitableMajor(suitableMajors);
        c.setRegistrationStart(LocalDate.now().minusDays(1));
        c.setRegistrationEnd(LocalDate.now().plusDays(endInDays));
        return c;
    }

    private Course course(long id, String name, String category, int sortOrder) {
        Course c = new Course();
        c.setId(id);
        c.setName(name);
        c.setCategory(category);
        c.setSortOrder(sortOrder);
        return c;
    }

    private List<Notification> insertedNotifications() {
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationMapper, org.mockito.Mockito.atLeastOnce()).insert(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void physicsStudentGetsPhysicsCompetitionNotAlgorithmContest() {
        when(profileMapper.selectOne(any())).thenReturn(physicsProfile(null));
        when(majorMapper.selectById(MAJOR_PHYSICS)).thenReturn(major("应用物理学"));
        when(competitionMapper.selectList(any())).thenReturn(Arrays.asList(
            competition(1, "蓝桥杯全国软件和信息技术专业人才大赛",
                "[\"计算机科学与技术\",\"软件工程\",\"人工智能\"]", 10),
            competition(2, "中国大学生物理学术竞赛",
                "[\"物理学\",\"应用物理学\",\"材料科学与工程\"]", 30),
            competition(3, "某不限专业公益大赛", "[\"*\"]", 5)
        ));
        when(courseMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(studyPlanMapper.selectList(any())).thenReturn(Collections.emptyList());

        service.ensureForUser(USER_ID);

        List<Notification> list = insertedNotifications();
        assertEquals(1, list.size());
        Notification n = list.get(0);
        assertTrue(n.getTitle().contains("中国大学生物理学术竞赛"), n.getTitle());
        assertTrue(n.getContent().contains("应用物理学"), n.getContent());
        assertFalse(n.getContent().contains("蓝桥杯"), n.getContent());
        assertFalse(n.getContent().contains("数据结构"), n.getContent());
        assertFalse(n.getTitle().contains("蓝桥杯"), n.getTitle());
    }

    @Test
    void noMatchingCompetitionMeansNoCompetitionNotification() {
        when(profileMapper.selectOne(any())).thenReturn(physicsProfile(null));
        when(majorMapper.selectById(MAJOR_PHYSICS)).thenReturn(major("应用物理学"));
        when(competitionMapper.selectList(any())).thenReturn(Collections.singletonList(
            competition(1, "蓝桥杯全国软件和信息技术专业人才大赛",
                "[\"计算机科学与技术\"]", 10)
        ));
        when(courseMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(studyPlanMapper.selectList(any())).thenReturn(Collections.emptyList());

        service.ensureForUser(USER_ID);

        verify(notificationMapper, never()).insert(any(Notification.class));
    }

    @Test
    void studyPlanNotificationUsesCourseFromCurrentMajor() {
        when(profileMapper.selectOne(any())).thenReturn(physicsProfile(null));
        when(majorMapper.selectById(MAJOR_PHYSICS)).thenReturn(major("应用物理学"));
        when(competitionMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(courseMapper.selectList(any())).thenReturn(Arrays.asList(
            course(1, "高等数学", "专业基础", 1),
            course(2, "力学", "专业基础", 2),
            course(3, "电磁学", "专业基础", 3),
            course(4, "大学英语", "通识必修", 1)
        ));
        StudyPlan p = new StudyPlan();
        p.setUserId(USER_ID);
        p.setPlanDate(LocalDate.now());
        p.setContent("重点攻克「力学」的薄弱环节（45分钟）");
        when(studyPlanMapper.selectList(any())).thenReturn(Collections.singletonList(p));

        service.ensureForUser(USER_ID);

        List<Notification> list = insertedNotifications();
        Notification plan = list.stream()
            .filter(n -> NotificationService.TITLE_STUDY_PLAN.equals(n.getTitle()))
            .findFirst().orElse(null);
        assertNotNull(plan);
        assertTrue(plan.getContent().contains("应用物理学"), plan.getContent());
        assertTrue(plan.getContent().contains("力学"), plan.getContent());
        assertFalse(plan.getContent().contains("数据结构"), plan.getContent());
        assertFalse(plan.getContent().contains("蓝桥杯"), plan.getContent());
    }

    @Test
    void portraitNotificationNeverMentionsAlgorithmScore() {
        Map<String, Object> portrait = new HashMap<>();
        Map<String, Object> scores = new HashMap<>();
        scores.put("overall", 72);
        portrait.put("scores", scores);
        when(profileMapper.selectOne(any())).thenReturn(physicsProfile(null));
        when(majorMapper.selectById(MAJOR_PHYSICS)).thenReturn(major("应用物理学"));

        service.notifyPortraitUpdated(USER_ID, portrait);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationMapper).insert(captor.capture());
        Notification n = captor.getValue();
        assertEquals(NotificationService.TITLE_PORTRAIT, n.getTitle());
        assertTrue(n.getContent().contains("应用物理学"), n.getContent());
        assertTrue(n.getContent().contains("72"), n.getContent());
        assertFalse(n.getContent().contains("算法"), n.getContent());
    }

    @Test
    void pickCompetitionPrefersExactMatchOverRelated() {
        when(competitionMapper.selectList(any())).thenReturn(Arrays.asList(
            // 同方向相关：物理类方向拿到「理科基础」里只列了其它专业的竞赛
            competition(1, "同方向相关竞赛", "[\"材料科学与工程\"]", 5),
            competition(2, "精确对口竞赛", "[\"应用物理学\"]", 20)
        ));
        Competition picked = service.pickCompetition("应用物理学");
        assertNotNull(picked);
        assertEquals("精确对口竞赛", picked.getName());
    }

    @Test
    void expiredCompetitionIsIgnored() {
        when(competitionMapper.selectList(any())).thenReturn(Collections.singletonList(
            competition(1, "已截止的物理竞赛", "[\"应用物理学\"]", -2)
        ));
        assertNull(service.pickCompetition("应用物理学"));
    }

    private Major major(String name) {
        Major m = new Major();
        m.setName(name);
        return m;
    }

    @Test
    void ensureIsIdempotentWhenNotificationsAlreadyExist() {
        StudentProfile p = physicsProfile("{\"summary\":\"ok\"}");
        when(profileMapper.selectOne(any())).thenReturn(p);
        when(majorMapper.selectById(MAJOR_PHYSICS)).thenReturn(major("应用物理学"));
        Notification existing = new Notification();
        existing.setUserId(USER_ID);
        existing.setTitle("「中国大学生物理学术竞赛」报名即将截止");
        Notification existingPortrait = new Notification();
        existingPortrait.setUserId(USER_ID);
        existingPortrait.setTitle(NotificationService.TITLE_PORTRAIT);
        when(notificationMapper.selectList(any())).thenReturn(Arrays.asList(existing, existingPortrait));
        when(studyPlanMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(competitionMapper.selectList(any())).thenReturn(Collections.emptyList());

        service.ensureForUser(USER_ID);

        verify(notificationMapper, never()).insert(any(Notification.class));
    }
}
