package com.zhitu.service;

import com.zhitu.ai.AIService;
import com.zhitu.entity.StudentProfile;
import com.zhitu.mapper.AiChatMapper;
import com.zhitu.mapper.AiPlanMapper;
import com.zhitu.mapper.CompetitionPlanMapper;
import com.zhitu.mapper.GrowthRecordMapper;
import com.zhitu.mapper.LearningRecordMapper;
import com.zhitu.mapper.MajorMapper;
import com.zhitu.mapper.NotificationMapper;
import com.zhitu.mapper.ResumeMapper;
import com.zhitu.mapper.StudentProfileMapper;
import com.zhitu.mapper.StudyCheckinMapper;
import com.zhitu.mapper.StudyPlanMapper;
import com.zhitu.mapper.UserMapper;
import com.zhitu.service.impl.StudentProfileServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 验证「换专业」会清空所有依赖旧专业的已生成数据。
 *
 * 真实故障：换专业只更新 student_profile 一行，画像(ai_portrait)、四年规划(ai_plan)、
 * 学习计划(study_plan)、打卡记录、简历(resume)、成长档案(growth_record)、AI 对话、
 * 站内通知全部残留，用户换专业后看到的还是旧专业的内容。
 */
class StudentProfileMajorChangeTest {

    private StudentProfileMapper profileMapper;
    private AiPlanMapper aiPlanMapper;
    private StudyPlanMapper studyPlanMapper;
    private LearningRecordMapper learningRecordMapper;
    private StudyCheckinMapper studyCheckinMapper;
    private ResumeMapper resumeMapper;
    private GrowthRecordMapper growthRecordMapper;
    private AiChatMapper aiChatMapper;
    private NotificationMapper notificationMapper;
    private CompetitionPlanMapper competitionPlanMapper;
    private MajorMapper majorMapper;
    private StudentProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        profileMapper = mock(StudentProfileMapper.class);
        UserMapper userMapper = mock(UserMapper.class);
        majorMapper = mock(MajorMapper.class);
        aiPlanMapper = mock(AiPlanMapper.class);
        studyPlanMapper = mock(StudyPlanMapper.class);
        learningRecordMapper = mock(LearningRecordMapper.class);
        studyCheckinMapper = mock(StudyCheckinMapper.class);
        resumeMapper = mock(ResumeMapper.class);
        growthRecordMapper = mock(GrowthRecordMapper.class);
        aiChatMapper = mock(AiChatMapper.class);
        notificationMapper = mock(NotificationMapper.class);
        competitionPlanMapper = mock(CompetitionPlanMapper.class);
        AIService aiService = mock(AIService.class);

        service = new StudentProfileServiceImpl(profileMapper, userMapper, majorMapper,
            aiPlanMapper, studyPlanMapper, learningRecordMapper, studyCheckinMapper,
            resumeMapper, growthRecordMapper, aiChatMapper, notificationMapper, competitionPlanMapper, aiService);

        when(majorMapper.selectById(any())).thenReturn(null);
    }

    private StudentProfile incoming(Long majorId) {
        StudentProfile p = new StudentProfile();
        p.setMajorId(majorId);
        p.setSchool("测试大学");
        p.setGrade("大二");
        p.setGpa("中等");
        p.setInterests("[]");
        p.setCareerGoal("就业");
        return p;
    }

    private StudentProfile existing(Long majorId) {
        StudentProfile p = new StudentProfile();
        p.setId(1L);
        p.setUserId(1L);
        p.setMajorId(majorId);
        return p;
    }

    @Test
    void majorChangedClearsPortraitPlanStudyPlanAndRecords() {
        when(profileMapper.selectOne(any())).thenReturn(existing(7L));

        service.saveProfile(1L, incoming(9L));

        // 画像必须被显式置 null（updateById 会跳过 null，所以走 update + wrapper）
        verify(profileMapper).update(isNull(), any());
        // 四年规划、学习计划、学习记录、打卡流水、简历、成长档案、AI 对话、通知都要删
        verify(aiPlanMapper).delete(any());
        verify(studyPlanMapper).delete(any());
        verify(learningRecordMapper).delete(any());
        verify(studyCheckinMapper).delete(any());
        verify(resumeMapper).delete(any());
        verify(growthRecordMapper).delete(any());
        verify(aiChatMapper).delete(any());
        verify(notificationMapper).delete(any());
        verify(competitionPlanMapper).delete(any());
    }

    @Test
    void sameMajorDoesNotClearDerivedData() {
        when(profileMapper.selectOne(any())).thenReturn(existing(7L));

        service.saveProfile(1L, incoming(7L));

        verify(profileMapper, never()).update(isNull(), any());
        verify(aiPlanMapper, never()).delete(any());
        verify(studyPlanMapper, never()).delete(any());
        verify(learningRecordMapper, never()).delete(any());
        verify(studyCheckinMapper, never()).delete(any());
        verify(resumeMapper, never()).delete(any());
        verify(growthRecordMapper, never()).delete(any());
        verify(aiChatMapper, never()).delete(any());
        verify(notificationMapper, never()).delete(any());
        verify(competitionPlanMapper, never()).delete(any());
    }

    @Test
    void firstTimeSaveDoesNotClear() {
        when(profileMapper.selectOne(any())).thenReturn(null);

        service.saveProfile(1L, incoming(7L));

        verify(aiPlanMapper, never()).delete(any());
        verify(learningRecordMapper, never()).delete(any());
        verify(resumeMapper, never()).delete(any());
        verify(growthRecordMapper, never()).delete(any());
    }
}
