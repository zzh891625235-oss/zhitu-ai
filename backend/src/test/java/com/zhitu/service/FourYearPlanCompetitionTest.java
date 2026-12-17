package com.zhitu.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhitu.ai.AIService;
import com.zhitu.entity.AiPlan;
import com.zhitu.entity.Competition;
import com.zhitu.entity.Major;
import com.zhitu.entity.StudentProfile;
import com.zhitu.exception.BusinessException;
import com.zhitu.mapper.AiPlanMapper;
import com.zhitu.mapper.CompetitionMapper;
import com.zhitu.mapper.MajorMapper;
import com.zhitu.mapper.StudentProfileMapper;
import com.zhitu.mapper.UserMapper;
import com.zhitu.service.impl.FourYearPlanServiceImpl;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * AI 成长规划（四年规划）的竞赛栏：可以按最新竞赛库自动更新，也能手动编辑；
 * 竞赛中心「加入计划」的竞赛按学年出现在对应位置，且不会被 AI 重规划冲掉。
 */
class FourYearPlanCompetitionTest {

    private static final long USER_ID = 1L;
    private static final long PHYSICS_MAJOR = 52L;

    private StudentProfileMapper profileMapper;
    private UserMapper userMapper;
    private AiPlanMapper aiPlanMapper;
    private MajorMapper majorMapper;
    private AIService aiService;
    private CompetitionMapper competitionMapper;
    private CompetitionPlanService competitionPlanService;
    private FourYearPlanServiceImpl service;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws Exception {
        profileMapper = mock(StudentProfileMapper.class);
        userMapper = mock(UserMapper.class);
        aiPlanMapper = mock(AiPlanMapper.class);
        majorMapper = mock(MajorMapper.class);
        aiService = mock(AIService.class);
        competitionMapper = mock(CompetitionMapper.class);
        competitionPlanService = mock(CompetitionPlanService.class);
        service = new FourYearPlanServiceImpl(profileMapper, userMapper, aiPlanMapper,
            majorMapper, aiService, competitionMapper, competitionPlanService);

        StudentProfile p = new StudentProfile();
        p.setUserId(USER_ID);
        p.setMajorId(PHYSICS_MAJOR);
        p.setGrade("大二");
        when(profileMapper.selectOne(any())).thenReturn(p);
        Major major = new Major();
        major.setId(PHYSICS_MAJOR);
        major.setName("应用物理学");
        when(majorMapper.selectById(PHYSICS_MAJOR)).thenReturn(major);
        when(competitionPlanService.joinedByGrade(anyLong())).thenReturn(new HashMap<>());
        when(aiService.chatForUser(anyLong(), anyString(), anyString())).thenReturn("离线模板");
    }

    private AiPlan storedPlan(String freshmanComps) throws Exception {
        String json = "{"
            + "\"overview\":\"测试规划\","
            + "\"freshman\":{\"theme\":\"适应\",\"goals\":[],\"courses\":[],\"skills\":[],\"competitions\":" + freshmanComps + ",\"tips\":\"\"},"
            + "\"sophomore\":{\"theme\":\"进阶\",\"goals\":[],\"courses\":[],\"skills\":[],\"competitions\":[],\"tips\":\"\"},"
            + "\"junior\":{\"theme\":\"冲刺\",\"goals\":[],\"courses\":[],\"skills\":[],\"competitions\":[],\"tips\":\"\"},"
            + "\"senior\":{\"theme\":\"收获\",\"goals\":[],\"courses\":[],\"skills\":[],\"competitions\":[],\"tips\":\"\"},"
            + "\"risks\":[],\"certificates\":[]}";
        AiPlan plan = new AiPlan();
        plan.setId(1L);
        plan.setUserId(USER_ID);
        plan.setPlanType("FOUR_YEAR");
        plan.setContent(json);
        plan.setStartDate(LocalDate.now());
        plan.setStatus("ACTIVE");
        return plan;
    }

    private Competition comp(long id, String name, String suitableMajor, String difficulty, int regStartOffset, int regEndOffset) {
        Competition c = new Competition();
        c.setId(id);
        c.setName(name);
        c.setSuitableMajor(suitableMajor);
        c.setDifficulty(difficulty);
        c.setRegistrationStart(LocalDate.now().plusDays(regStartOffset));
        c.setRegistrationEnd(LocalDate.now().plusDays(regEndOffset));
        c.setOfficialUrl("https://example.com/" + id);
        return c;
    }

    private String savedContent() throws Exception {
        ArgumentCaptor<AiPlan> captor = ArgumentCaptor.forClass(AiPlan.class);
        verify(aiPlanMapper).insert(captor.capture());
        return captor.getValue().getContent();
    }

    @Test
    @SuppressWarnings("unchecked")
    void refreshWithoutAiKeyPicksMajorRelevantCompetitionByRule() throws Exception {
        when(aiPlanMapper.selectOne(any())).thenReturn(storedPlan("[\"旧比赛\"]"));
        when(competitionMapper.selectList(any())).thenReturn(Arrays.asList(
            comp(1, "蓝桥杯全国软件和信息技术专业人才大赛", "[\"计算机科学与技术\"]", "BEGINNER", -5, 10),
            comp(2, "中国大学生物理学术竞赛", "[\"物理学\",\"应用物理学\"]", "BEGINNER", -5, 20),
            comp(3, "全国大学生光电设计竞赛", "[\"光电信息科学与工程\"]", "INTERMEDIATE", -1, 30),
            comp(4, "某不限专业公益大赛", "[\"*\"]", "BEGINNER", -1, 15)
        ));

        Map<String, Object> updated = service.refreshCompetitions(USER_ID, "freshman");

        String content = savedContent();
        Map<String, Object> persisted = mapper.readValue(content, Map.class);
        Map<String, Object> freshman = (Map<String, Object>) persisted.get("freshman");
        List<String> comps = (List<String>) freshman.get("competitions");
        assertTrue(comps.contains("中国大学生物理学术竞赛"), String.valueOf(comps));
        assertFalse(comps.contains("蓝桥杯全国软件和信息技术专业人才大赛"), String.valueOf(comps));
        // 物理学术竞赛（精确对口 + 报名中 + 入门）应排在面向全校的公益大赛之前
        assertTrue(comps.indexOf("中国大学生物理学术竞赛") < comps.indexOf("某不限专业公益大赛"));
        // 保存到 ai_plan 的 JSON 不应混入响应期字段
        assertFalse(content.contains("joinedCompetitions"));
        // 返回给前端的结果附带了 joinedCompetitions
        assertNotNull(updated.get("joinedCompetitions"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void refreshUsesAiPicksButRejectsHallucinatedNames() throws Exception {
        when(aiPlanMapper.selectOne(any())).thenReturn(storedPlan("[]"));
        when(competitionMapper.selectList(any())).thenReturn(Arrays.asList(
            comp(1, "中国大学生物理学术竞赛", "[\"物理学\",\"应用物理学\"]", "BEGINNER", -5, 20),
            comp(2, "全国大学生物理实验竞赛", "[\"物理学\",\"应用物理学\"]", "BEGINNER", -5, 25),
            comp(3, "全国大学生光电设计竞赛", "[\"光电信息科学与工程\"]", "BEGINNER", -5, 30)
        ));
        when(aiService.chatForUser(anyLong(), anyString(), anyString()))
            .thenReturn("[\"全国大学生物理实验竞赛\",\"中国大学生物理学术竞赛\",\"AI编造的竞赛\"]");

        service.refreshCompetitions(USER_ID, "freshman");

        Map<String, Object> persisted = mapper.readValue(savedContent(), Map.class);
        List<String> comps = (List<String>) ((Map<String, Object>) persisted.get("freshman")).get("competitions");
        assertEquals(Arrays.asList("全国大学生物理实验竞赛", "中国大学生物理学术竞赛"), comps);
    }

    @Test
    void refreshRequiresExistingPlanAndValidGrade() {
        when(aiPlanMapper.selectOne(any())).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.refreshCompetitions(USER_ID, "大一"));
        assertEquals(404, ex.getCode());
        assertThrows(IllegalArgumentException.class,
            () -> service.refreshCompetitions(USER_ID, "研一"));
        verify(aiPlanMapper, never()).insert(any(AiPlan.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void manualUpdateCompetitionsTrimsDedupesAndSaves() throws Exception {
        when(aiPlanMapper.selectOne(any())).thenReturn(storedPlan("[]"));

        service.updateCompetitions(USER_ID, "junior", Arrays.asList("  数学建模  ", "数学建模", "", " 挑战杯 "));

        Map<String, Object> persisted = mapper.readValue(savedContent(), Map.class);
        List<String> comps = (List<String>) ((Map<String, Object>) persisted.get("junior")).get("competitions");
        assertEquals(Arrays.asList("数学建模", "挑战杯"), comps);
    }

    @Test
    void manualUpdateRejectsTooManyOrMissingPlan() {
        when(aiPlanMapper.selectOne(any())).thenReturn(null);
        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.updateCompetitions(USER_ID, "freshman", Collections.singletonList("A")));
        assertEquals(404, ex.getCode());

        when(aiPlanMapper.selectOne(any())).thenReturn(storedPlanQuietly());
        List<String> nine = new ArrayList<>();
        for (int i = 0; i < 9; i++) nine.add("比赛" + i);
        assertThrows(IllegalArgumentException.class,
            () -> service.updateCompetitions(USER_ID, "freshman", nine));
    }

    private AiPlan storedPlanQuietly() {
        try {
            return storedPlan("[]");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void getPlanMergesJoinedCompetitionsWithoutPersistingThem() throws Exception {
        when(aiPlanMapper.selectOne(any())).thenReturn(storedPlan("[\"AI 建议的竞赛\"]"));
        Map<String, List<Map<String, Object>>> joined = new HashMap<>();
        Map<String, Object> item = new HashMap<>();
        item.put("competitionId", 10L);
        item.put("name", "中国大学生物理学术竞赛");
        item.put("grade", "freshman");
        item.put("gradeLabel", "大一");
        joined.put("freshman", Collections.singletonList(item));
        when(competitionPlanService.joinedByGrade(USER_ID)).thenReturn(joined);

        Map<String, Object> plan = service.getPlan(USER_ID);

        Map<String, List<Map<String, Object>>> merged =
            (Map<String, List<Map<String, Object>>>) plan.get("joinedCompetitions");
        assertEquals(1, merged.get("freshman").size());
        assertEquals("中国大学生物理学术竞赛", merged.get("freshman").get(0).get("name"));
        // AI 建议的竞赛仍在原位
        List<String> comps = (List<String>) ((Map<String, Object>) plan.get("freshman")).get("competitions");
        assertEquals(Collections.singletonList("AI 建议的竞赛"), comps);
    }
}
