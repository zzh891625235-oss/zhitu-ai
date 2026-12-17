-- ============================================================
-- 课程字典 · 理学细分专业刷新（H2 demo profile，每次启动幂等执行）
-- 由 scripts/gen-courses.mjs 生成，请勿手工编辑；修改课程请改 scripts/course-templates.mjs
--
-- 背景：旧版把理科 17 个专业都铺成同一套「数学 + 物理 + 化学 + 生物」
-- 大杂烩课程，物理专业也会出现无机化学 / 细胞生物学。这里删除旧课程中
-- 不属于该专业的条目，并补齐各细分方向的新课程（已存在的同名课程保留原 id）。
-- ============================================================

-- ============================================================

-- 数学类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'))
  AND name NOT IN ('数学分析(一)', '高等代数(一)', '解析几何', '数学分析(二)', '高等代数(二)', '常微分方程', '复变函数', '概率论与数理统计', '抽象代数', '实变函数', '数值分析', '偏微分方程', '泛函分析', '数学建模');

-- 数学类 · 2 个专业：数学与应用数学、信息与计算科学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '数学分析(一)' AS name, '极限、连续、导数与一元积分理论' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '高等代数(一)' AS name, '多项式、行列式、矩阵与线性方程组' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '解析几何' AS name, '向量代数、平面与空间直线、二次曲面' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 3 AS sort_order
    UNION ALL SELECT '数学分析(二)' AS name, '级数、多元微积分与含参变量积分' AS description, 'INTERMEDIATE' AS difficulty, '大一下' AS semester, '专业基础' AS category, 4 AS sort_order
    UNION ALL SELECT '高等代数(二)' AS name, '线性空间、线性变换、特征值与二次型' AS description, 'INTERMEDIATE' AS difficulty, '大一下' AS semester, '专业基础' AS category, 5 AS sort_order
    UNION ALL SELECT '常微分方程' AS name, '一阶与高阶方程解法、定性理论与应用' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 6 AS sort_order
    UNION ALL SELECT '复变函数' AS name, '解析函数、复积分、级数与留数定理' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 7 AS sort_order
    UNION ALL SELECT '概率论与数理统计' AS name, '随机变量、参数估计与假设检验' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业基础' AS category, 8 AS sort_order
    UNION ALL SELECT '抽象代数' AS name, '群、环、域的基本概念与结构定理' AS description, 'ADVANCED' AS difficulty, '大二下' AS semester, '专业核心' AS category, 9 AS sort_order
    UNION ALL SELECT '实变函数' AS name, '测度论基础、可测函数与勒贝格积分' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '专业核心' AS category, 10 AS sort_order
    UNION ALL SELECT '数值分析' AS name, '插值、数值积分、线性方程组与常微分方程数值解' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '专业核心' AS category, 11 AS sort_order
    UNION ALL SELECT '偏微分方程' AS name, '三类典型方程定解问题与分离变量法' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '专业核心' AS category, 12 AS sort_order
    UNION ALL SELECT '泛函分析' AS name, '度量空间、赋范空间、希尔伯特空间与算子理论' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '专业核心' AS category, 13 AS sort_order
    UNION ALL SELECT '数学建模' AS name, '实际问题抽象建模、模型求解与论文写作' AS description, 'INTERMEDIATE' AS difficulty, '大三下' AS semester, '实践教学' AS category, 14 AS sort_order
) c
WHERE m.name IN ('数学与应用数学', '信息与计算科学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '极限、连续、导数与一元积分理论', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '数学分析(一)' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '多项式、行列式、矩阵与线性方程组', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '高等代数(一)' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '向量代数、平面与空间直线、二次曲面', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 3 WHERE name = '解析几何' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '级数、多元微积分与含参变量积分', difficulty = 'INTERMEDIATE', semester = '大一下', category = '专业基础', sort_order = 4 WHERE name = '数学分析(二)' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '线性空间、线性变换、特征值与二次型', difficulty = 'INTERMEDIATE', semester = '大一下', category = '专业基础', sort_order = 5 WHERE name = '高等代数(二)' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '一阶与高阶方程解法、定性理论与应用', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 6 WHERE name = '常微分方程' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '解析函数、复积分、级数与留数定理', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 7 WHERE name = '复变函数' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '随机变量、参数估计与假设检验', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业基础', sort_order = 8 WHERE name = '概率论与数理统计' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '群、环、域的基本概念与结构定理', difficulty = 'ADVANCED', semester = '大二下', category = '专业核心', sort_order = 9 WHERE name = '抽象代数' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '测度论基础、可测函数与勒贝格积分', difficulty = 'ADVANCED', semester = '大三上', category = '专业核心', sort_order = 10 WHERE name = '实变函数' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '插值、数值积分、线性方程组与常微分方程数值解', difficulty = 'INTERMEDIATE', semester = '大三上', category = '专业核心', sort_order = 11 WHERE name = '数值分析' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '三类典型方程定解问题与分离变量法', difficulty = 'ADVANCED', semester = '大三下', category = '专业核心', sort_order = 12 WHERE name = '偏微分方程' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '度量空间、赋范空间、希尔伯特空间与算子理论', difficulty = 'ADVANCED', semester = '大三下', category = '专业核心', sort_order = 13 WHERE name = '泛函分析' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));
UPDATE course SET description = '实际问题抽象建模、模型求解与论文写作', difficulty = 'INTERMEDIATE', semester = '大三下', category = '实践教学', sort_order = 14 WHERE name = '数学建模' AND major_id IN (SELECT id FROM major WHERE name IN ('数学与应用数学', '信息与计算科学'));

-- 物理类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'))
  AND name NOT IN ('高等数学', '力学', '电磁学', '热学', '光学', '数学物理方法', '原子物理学', '理论力学', '模拟与数字电子技术', '电动力学', '量子力学', '热力学与统计物理', '固体物理', '近代物理实验');

-- 物理类 · 2 个专业：物理学、应用物理学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '高等数学' AS name, '极限、导数、积分、级数与常微分方程' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '力学' AS name, '质点与刚体运动、振动波动与流体力学基础' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '电磁学' AS name, '静电场、恒定磁场、电磁感应与麦克斯韦方程组' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 3 AS sort_order
    UNION ALL SELECT '热学' AS name, '气体动理论、热力学定律与相变基础' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 4 AS sort_order
    UNION ALL SELECT '光学' AS name, '几何光学、干涉、衍射与偏振' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业基础' AS category, 5 AS sort_order
    UNION ALL SELECT '数学物理方法' AS name, '复变函数、积分变换与数学物理方程' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业基础' AS category, 6 AS sort_order
    UNION ALL SELECT '原子物理学' AS name, '原子结构、光谱、量子概念与原子核基础' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 7 AS sort_order
    UNION ALL SELECT '理论力学' AS name, '拉格朗日力学、哈密顿力学与刚体动力学' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 8 AS sort_order
    UNION ALL SELECT '模拟与数字电子技术' AS name, '二极管三极管电路、运算放大器与逻辑电路' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业基础' AS category, 9 AS sort_order
    UNION ALL SELECT '电动力学' AS name, '矢量分析、静电磁场、电磁波与相对论电动力学' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '专业核心' AS category, 10 AS sort_order
    UNION ALL SELECT '量子力学' AS name, '波函数、薛定谔方程、算符与自旋' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '专业核心' AS category, 11 AS sort_order
    UNION ALL SELECT '热力学与统计物理' AS name, '热力学函数、系综理论与统计分布' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '专业核心' AS category, 12 AS sort_order
    UNION ALL SELECT '固体物理' AS name, '晶格、能带、声子与半导体基础' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '专业核心' AS category, 13 AS sort_order
    UNION ALL SELECT '近代物理实验' AS name, '光谱、核磁、光电与真空实验技能训练' AS description, 'INTERMEDIATE' AS difficulty, '大三下' AS semester, '实践教学' AS category, 14 AS sort_order
) c
WHERE m.name IN ('物理学', '应用物理学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '极限、导数、积分、级数与常微分方程', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '高等数学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '质点与刚体运动、振动波动与流体力学基础', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '力学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '静电场、恒定磁场、电磁感应与麦克斯韦方程组', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 3 WHERE name = '电磁学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '气体动理论、热力学定律与相变基础', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 4 WHERE name = '热学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '几何光学、干涉、衍射与偏振', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业基础', sort_order = 5 WHERE name = '光学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '复变函数、积分变换与数学物理方程', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业基础', sort_order = 6 WHERE name = '数学物理方法' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '原子结构、光谱、量子概念与原子核基础', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 7 WHERE name = '原子物理学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '拉格朗日力学、哈密顿力学与刚体动力学', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 8 WHERE name = '理论力学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '二极管三极管电路、运算放大器与逻辑电路', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业基础', sort_order = 9 WHERE name = '模拟与数字电子技术' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '矢量分析、静电磁场、电磁波与相对论电动力学', difficulty = 'ADVANCED', semester = '大三上', category = '专业核心', sort_order = 10 WHERE name = '电动力学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '波函数、薛定谔方程、算符与自旋', difficulty = 'ADVANCED', semester = '大三上', category = '专业核心', sort_order = 11 WHERE name = '量子力学' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '热力学函数、系综理论与统计分布', difficulty = 'ADVANCED', semester = '大三上', category = '专业核心', sort_order = 12 WHERE name = '热力学与统计物理' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '晶格、能带、声子与半导体基础', difficulty = 'ADVANCED', semester = '大三下', category = '专业核心', sort_order = 13 WHERE name = '固体物理' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));
UPDATE course SET description = '光谱、核磁、光电与真空实验技能训练', difficulty = 'INTERMEDIATE', semester = '大三下', category = '实践教学', sort_order = 14 WHERE name = '近代物理实验' AND major_id IN (SELECT id FROM major WHERE name IN ('物理学', '应用物理学'));

-- 化学类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'))
  AND name NOT IN ('高等数学', '无机化学', '有机化学', '分析化学', '物理化学', '化工原理', '结构化学', '仪器分析', '高分子化学', '综合化学实验', '精细化学品化学', '绿色化学与催化');

-- 化学类 · 2 个专业：化学、应用化学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '高等数学' AS name, '极限、导数、积分、级数与常微分方程' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '无机化学' AS name, '原子结构、化学键、配合物与元素化学' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '有机化学' AS name, '烃类、含氧含氮化合物与反应机理基础' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 3 AS sort_order
    UNION ALL SELECT '分析化学' AS name, '滴定分析、误差处理与仪器分析方法' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 4 AS sort_order
    UNION ALL SELECT '物理化学' AS name, '化学热力学、相平衡、电化学与动力学' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 5 AS sort_order
    UNION ALL SELECT '化工原理' AS name, '流体流动、传热、传质与分离单元操作' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业基础' AS category, 6 AS sort_order
    UNION ALL SELECT '结构化学' AS name, '量子化学基础、分子结构与晶体结构' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 7 AS sort_order
    UNION ALL SELECT '仪器分析' AS name, '光谱、色谱、电化学与质谱分析技术' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 8 AS sort_order
    UNION ALL SELECT '高分子化学' AS name, '聚合反应机理、高分子结构与性能' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '专业核心' AS category, 9 AS sort_order
    UNION ALL SELECT '综合化学实验' AS name, '无机、有机、物化综合实验设计与操作' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '实践教学' AS category, 10 AS sort_order
    UNION ALL SELECT '精细化学品化学' AS name, '表面活性剂、涂料、农药与日化产品化学' AS description, 'INTERMEDIATE' AS difficulty, '大三下' AS semester, '专业选修' AS category, 11 AS sort_order
    UNION ALL SELECT '绿色化学与催化' AS name, '绿色合成、催化原理与过程强化' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '专业选修' AS category, 12 AS sort_order
) c
WHERE m.name IN ('化学', '应用化学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '极限、导数、积分、级数与常微分方程', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '高等数学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '原子结构、化学键、配合物与元素化学', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '无机化学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '烃类、含氧含氮化合物与反应机理基础', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 3 WHERE name = '有机化学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '滴定分析、误差处理与仪器分析方法', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 4 WHERE name = '分析化学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '化学热力学、相平衡、电化学与动力学', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 5 WHERE name = '物理化学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '流体流动、传热、传质与分离单元操作', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业基础', sort_order = 6 WHERE name = '化工原理' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '量子化学基础、分子结构与晶体结构', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 7 WHERE name = '结构化学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '光谱、色谱、电化学与质谱分析技术', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 8 WHERE name = '仪器分析' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '聚合反应机理、高分子结构与性能', difficulty = 'INTERMEDIATE', semester = '大三上', category = '专业核心', sort_order = 9 WHERE name = '高分子化学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '无机、有机、物化综合实验设计与操作', difficulty = 'INTERMEDIATE', semester = '大三上', category = '实践教学', sort_order = 10 WHERE name = '综合化学实验' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '表面活性剂、涂料、农药与日化产品化学', difficulty = 'INTERMEDIATE', semester = '大三下', category = '专业选修', sort_order = 11 WHERE name = '精细化学品化学' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));
UPDATE course SET description = '绿色合成、催化原理与过程强化', difficulty = 'ADVANCED', semester = '大三下', category = '专业选修', sort_order = 12 WHERE name = '绿色化学与催化' AND major_id IN (SELECT id FROM major WHERE name IN ('化学', '应用化学'));

-- 生物类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'))
  AND name NOT IN ('普通生物学', '无机与分析化学', '有机化学', '生物化学', '细胞生物学', '微生物学', '遗传学', '分子生物学', '生物统计学', '生理学', '生物信息学', '基因工程', '生态学', '生物综合实验');

-- 生物类 · 3 个专业：生物科学、生物技术、生态学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '普通生物学' AS name, '生命的基本特征、细胞、遗传与演化总览' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '无机与分析化学' AS name, '溶液平衡、滴定分析与仪器分析基础' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '有机化学' AS name, '烃类、含氧含氮化合物与生物分子基础' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 3 AS sort_order
    UNION ALL SELECT '生物化学' AS name, '蛋白质、酶、糖脂代谢与核酸化学' AS description, 'INTERMEDIATE' AS difficulty, '大一下' AS semester, '专业核心' AS category, 4 AS sort_order
    UNION ALL SELECT '细胞生物学' AS name, '细胞结构、代谢、分裂分化与信号转导' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 5 AS sort_order
    UNION ALL SELECT '微生物学' AS name, '微生物形态、生理、遗传与免疫基础' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 6 AS sort_order
    UNION ALL SELECT '遗传学' AS name, '孟德尔遗传、连锁交换、基因突变与变异' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 7 AS sort_order
    UNION ALL SELECT '分子生物学' AS name, '基因复制、转录翻译与表达调控' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 8 AS sort_order
    UNION ALL SELECT '生物统计学' AS name, '实验设计与生物数据的统计推断' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业基础' AS category, 9 AS sort_order
    UNION ALL SELECT '生理学' AS name, '动物与人体各系统生理功能' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '专业核心' AS category, 10 AS sort_order
    UNION ALL SELECT '生物信息学' AS name, '序列比对、基因注释与结构分析' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '前沿拓展' AS category, 11 AS sort_order
    UNION ALL SELECT '基因工程' AS name, '分子克隆、表达载体与定向改造技术' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '专业选修' AS category, 12 AS sort_order
    UNION ALL SELECT '生态学' AS name, '个体、种群、群落与生态系统' AS description, 'INTERMEDIATE' AS difficulty, '大三下' AS semester, '专业核心' AS category, 13 AS sort_order
    UNION ALL SELECT '生物综合实验' AS name, '分子、细胞与生化实验综合训练' AS description, 'INTERMEDIATE' AS difficulty, '大三下' AS semester, '实践教学' AS category, 14 AS sort_order
) c
WHERE m.name IN ('生物科学', '生物技术', '生态学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '生命的基本特征、细胞、遗传与演化总览', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '普通生物学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '溶液平衡、滴定分析与仪器分析基础', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '无机与分析化学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '烃类、含氧含氮化合物与生物分子基础', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 3 WHERE name = '有机化学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '蛋白质、酶、糖脂代谢与核酸化学', difficulty = 'INTERMEDIATE', semester = '大一下', category = '专业核心', sort_order = 4 WHERE name = '生物化学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '细胞结构、代谢、分裂分化与信号转导', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 5 WHERE name = '细胞生物学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '微生物形态、生理、遗传与免疫基础', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 6 WHERE name = '微生物学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '孟德尔遗传、连锁交换、基因突变与变异', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 7 WHERE name = '遗传学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '基因复制、转录翻译与表达调控', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 8 WHERE name = '分子生物学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '实验设计与生物数据的统计推断', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业基础', sort_order = 9 WHERE name = '生物统计学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '动物与人体各系统生理功能', difficulty = 'INTERMEDIATE', semester = '大三上', category = '专业核心', sort_order = 10 WHERE name = '生理学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '序列比对、基因注释与结构分析', difficulty = 'ADVANCED', semester = '大三上', category = '前沿拓展', sort_order = 11 WHERE name = '生物信息学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '分子克隆、表达载体与定向改造技术', difficulty = 'ADVANCED', semester = '大三下', category = '专业选修', sort_order = 12 WHERE name = '基因工程' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '个体、种群、群落与生态系统', difficulty = 'INTERMEDIATE', semester = '大三下', category = '专业核心', sort_order = 13 WHERE name = '生态学' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));
UPDATE course SET description = '分子、细胞与生化实验综合训练', difficulty = 'INTERMEDIATE', semester = '大三下', category = '实践教学', sort_order = 14 WHERE name = '生物综合实验' AND major_id IN (SELECT id FROM major WHERE name IN ('生物科学', '生物技术', '生态学'));

-- 天文学类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'))
  AND name NOT IN ('高等数学', '力学', '天文学导论', '电磁学', '热学', '光学', '原子物理学', '理论力学', '天体物理学', '量子力学', '天体力学', '实测天体物理', '宇宙学');

-- 天文学类 · 1 个专业：天文学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '高等数学' AS name, '极限、导数、积分、级数与常微分方程' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '力学' AS name, '质点与刚体运动、振动波动与流体力学基础' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '天文学导论' AS name, '天球坐标、天体运动与望远镜观测基础' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 3 AS sort_order
    UNION ALL SELECT '电磁学' AS name, '静电场、恒定磁场、电磁感应与麦克斯韦方程组' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 4 AS sort_order
    UNION ALL SELECT '热学' AS name, '气体动理论、热力学定律与相变基础' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 5 AS sort_order
    UNION ALL SELECT '光学' AS name, '几何光学、干涉、衍射与偏振' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业基础' AS category, 6 AS sort_order
    UNION ALL SELECT '原子物理学' AS name, '原子结构、光谱与量子概念' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业基础' AS category, 7 AS sort_order
    UNION ALL SELECT '理论力学' AS name, '拉格朗日力学、哈密顿力学与刚体动力学' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 8 AS sort_order
    UNION ALL SELECT '天体物理学' AS name, '恒星结构演化、星际介质与星系物理' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 9 AS sort_order
    UNION ALL SELECT '量子力学' AS name, '波函数、薛定谔方程、算符与自旋' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '专业核心' AS category, 10 AS sort_order
    UNION ALL SELECT '天体力学' AS name, '二体问题、摄动理论与轨道计算' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '专业核心' AS category, 11 AS sort_order
    UNION ALL SELECT '实测天体物理' AS name, '测光、光谱观测与天文数据处理' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '实践教学' AS category, 12 AS sort_order
    UNION ALL SELECT '宇宙学' AS name, '宇宙大尺度结构、暗物质与宇宙演化' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '前沿拓展' AS category, 13 AS sort_order
) c
WHERE m.name IN ('天文学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '极限、导数、积分、级数与常微分方程', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '高等数学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '质点与刚体运动、振动波动与流体力学基础', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '力学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '天球坐标、天体运动与望远镜观测基础', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 3 WHERE name = '天文学导论' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '静电场、恒定磁场、电磁感应与麦克斯韦方程组', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 4 WHERE name = '电磁学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '气体动理论、热力学定律与相变基础', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 5 WHERE name = '热学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '几何光学、干涉、衍射与偏振', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业基础', sort_order = 6 WHERE name = '光学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '原子结构、光谱与量子概念', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业基础', sort_order = 7 WHERE name = '原子物理学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '拉格朗日力学、哈密顿力学与刚体动力学', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 8 WHERE name = '理论力学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '恒星结构演化、星际介质与星系物理', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 9 WHERE name = '天体物理学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '波函数、薛定谔方程、算符与自旋', difficulty = 'ADVANCED', semester = '大三上', category = '专业核心', sort_order = 10 WHERE name = '量子力学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '二体问题、摄动理论与轨道计算', difficulty = 'ADVANCED', semester = '大三上', category = '专业核心', sort_order = 11 WHERE name = '天体力学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '测光、光谱观测与天文数据处理', difficulty = 'INTERMEDIATE', semester = '大三上', category = '实践教学', sort_order = 12 WHERE name = '实测天体物理' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));
UPDATE course SET description = '宇宙大尺度结构、暗物质与宇宙演化', difficulty = 'ADVANCED', semester = '大三下', category = '前沿拓展', sort_order = 13 WHERE name = '宇宙学' AND major_id IN (SELECT id FROM major WHERE name IN ('天文学'));

-- 地学类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'))
  AND name NOT IN ('地球科学概论', '高等数学', '自然地理学', '地图学', '普通地质学', '遥感原理与应用', '地理信息系统', '地球物理学基础', '气象学与气候学', '海洋科学导论', '地学数据分析', '地学野外实习', '全球变化与可持续发展');

-- 地学类 · 5 个专业：地理科学、大气科学、海洋科学、地质学、地球物理学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '地球科学概论' AS name, '地球圈层结构、地质作用与地球系统' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '高等数学' AS name, '极限、导数、积分、级数与常微分方程' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '自然地理学' AS name, '气候、地貌、水文、土壤与生物地理' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 3 AS sort_order
    UNION ALL SELECT '地图学' AS name, '地图投影、地图符号与空间信息可视化' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 4 AS sort_order
    UNION ALL SELECT '普通地质学' AS name, '矿物岩石、构造运动与地质演化' AS description, 'BEGINNER' AS difficulty, '大一下' AS semester, '专业基础' AS category, 5 AS sort_order
    UNION ALL SELECT '遥感原理与应用' AS name, '电磁波谱、遥感影像解译与地学应用' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 6 AS sort_order
    UNION ALL SELECT '地理信息系统' AS name, '空间数据模型、空间分析与 GIS 制图' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 7 AS sort_order
    UNION ALL SELECT '地球物理学基础' AS name, '地震波、重磁电法与地球内部结构' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 8 AS sort_order
    UNION ALL SELECT '气象学与气候学' AS name, '大气热力动力过程、天气系统与气候' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业选修' AS category, 9 AS sort_order
    UNION ALL SELECT '海洋科学导论' AS name, '海洋物理、化学、生物与地质过程' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业选修' AS category, 10 AS sort_order
    UNION ALL SELECT '地学数据分析' AS name, '地学观测数据处理与 Python 实战' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '前沿拓展' AS category, 11 AS sort_order
    UNION ALL SELECT '地学野外实习' AS name, '地质剖面、地貌与水文野外调查方法' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '实践教学' AS category, 12 AS sort_order
    UNION ALL SELECT '全球变化与可持续发展' AS name, '气候变化、人类活动与地球系统响应' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '前沿拓展' AS category, 13 AS sort_order
) c
WHERE m.name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '地球圈层结构、地质作用与地球系统', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '地球科学概论' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '极限、导数、积分、级数与常微分方程', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '高等数学' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '气候、地貌、水文、土壤与生物地理', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 3 WHERE name = '自然地理学' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '地图投影、地图符号与空间信息可视化', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 4 WHERE name = '地图学' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '矿物岩石、构造运动与地质演化', difficulty = 'BEGINNER', semester = '大一下', category = '专业基础', sort_order = 5 WHERE name = '普通地质学' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '电磁波谱、遥感影像解译与地学应用', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 6 WHERE name = '遥感原理与应用' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '空间数据模型、空间分析与 GIS 制图', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 7 WHERE name = '地理信息系统' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '地震波、重磁电法与地球内部结构', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 8 WHERE name = '地球物理学基础' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '大气热力动力过程、天气系统与气候', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业选修', sort_order = 9 WHERE name = '气象学与气候学' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '海洋物理、化学、生物与地质过程', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业选修', sort_order = 10 WHERE name = '海洋科学导论' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '地学观测数据处理与 Python 实战', difficulty = 'INTERMEDIATE', semester = '大三上', category = '前沿拓展', sort_order = 11 WHERE name = '地学数据分析' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '地质剖面、地貌与水文野外调查方法', difficulty = 'INTERMEDIATE', semester = '大三上', category = '实践教学', sort_order = 12 WHERE name = '地学野外实习' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));
UPDATE course SET description = '气候变化、人类活动与地球系统响应', difficulty = 'ADVANCED', semester = '大三下', category = '前沿拓展', sort_order = 13 WHERE name = '全球变化与可持续发展' AND major_id IN (SELECT id FROM major WHERE name IN ('地理科学', '大气科学', '海洋科学', '地质学', '地球物理学'));

-- 心理学类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'))
  AND name NOT IN ('普通心理学', '心理学史', '发展心理学', '实验心理学', '心理统计学', '心理测量学', '人格心理学', '社会心理学', '认知心理学', '异常心理学', '心理咨询与治疗', '心理学研究方法');

-- 心理学类 · 1 个专业：心理学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '普通心理学' AS name, '心理现象、心理学流派与研究方法总览' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '心理学史' AS name, '西方与近代心理学思想的发展脉络' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '发展心理学' AS name, '个体毕生认知、情绪与社会性发展' AS description, 'INTERMEDIATE' AS difficulty, '大一下' AS semester, '专业核心' AS category, 3 AS sort_order
    UNION ALL SELECT '实验心理学' AS name, '实验设计、变量控制与经典实验范式' AS description, 'INTERMEDIATE' AS difficulty, '大一下' AS semester, '专业核心' AS category, 4 AS sort_order
    UNION ALL SELECT '心理统计学' AS name, '描述统计、推断统计与 SPSS / R 应用' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业基础' AS category, 5 AS sort_order
    UNION ALL SELECT '心理测量学' AS name, '测验编制、信效度分析与常用量表' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 6 AS sort_order
    UNION ALL SELECT '人格心理学' AS name, '人格理论、特质与人格评估' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 7 AS sort_order
    UNION ALL SELECT '社会心理学' AS name, '社会认知、态度、人际影响与群体行为' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 8 AS sort_order
    UNION ALL SELECT '认知心理学' AS name, '注意、记忆、语言与问题解决的加工机制' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '专业核心' AS category, 9 AS sort_order
    UNION ALL SELECT '异常心理学' AS name, '心理障碍的分类、成因与评估诊断' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '专业核心' AS category, 10 AS sort_order
    UNION ALL SELECT '心理咨询与治疗' AS name, '咨询关系、主要流派与临床伦理' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '专业选修' AS category, 11 AS sort_order
    UNION ALL SELECT '心理学研究方法' AS name, '问卷、访谈、个案研究与论文写作' AS description, 'INTERMEDIATE' AS difficulty, '大三下' AS semester, '实践教学' AS category, 12 AS sort_order
) c
WHERE m.name IN ('心理学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '心理现象、心理学流派与研究方法总览', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '普通心理学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '西方与近代心理学思想的发展脉络', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '心理学史' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '个体毕生认知、情绪与社会性发展', difficulty = 'INTERMEDIATE', semester = '大一下', category = '专业核心', sort_order = 3 WHERE name = '发展心理学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '实验设计、变量控制与经典实验范式', difficulty = 'INTERMEDIATE', semester = '大一下', category = '专业核心', sort_order = 4 WHERE name = '实验心理学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '描述统计、推断统计与 SPSS / R 应用', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业基础', sort_order = 5 WHERE name = '心理统计学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '测验编制、信效度分析与常用量表', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 6 WHERE name = '心理测量学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '人格理论、特质与人格评估', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 7 WHERE name = '人格心理学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '社会认知、态度、人际影响与群体行为', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 8 WHERE name = '社会心理学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '注意、记忆、语言与问题解决的加工机制', difficulty = 'INTERMEDIATE', semester = '大三上', category = '专业核心', sort_order = 9 WHERE name = '认知心理学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '心理障碍的分类、成因与评估诊断', difficulty = 'INTERMEDIATE', semester = '大三上', category = '专业核心', sort_order = 10 WHERE name = '异常心理学' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '咨询关系、主要流派与临床伦理', difficulty = 'ADVANCED', semester = '大三下', category = '专业选修', sort_order = 11 WHERE name = '心理咨询与治疗' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));
UPDATE course SET description = '问卷、访谈、个案研究与论文写作', difficulty = 'INTERMEDIATE', semester = '大三下', category = '实践教学', sort_order = 12 WHERE name = '心理学研究方法' AND major_id IN (SELECT id FROM major WHERE name IN ('心理学'));

-- 统计学类：删除旧模板残留（不属于本组的专业课）
DELETE FROM course
WHERE category NOT IN ('通识必修', '通识选修', '综合实践')
  AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'))
  AND name NOT IN ('数学分析', '高等代数', '概率论', '数理统计', '回归分析', '抽样技术与调查', '多元统计分析', '非参数统计', '时间序列分析', '随机过程', '统计计算与 R 语言', '贝叶斯统计', '数据挖掘');

-- 统计学类 · 1 个专业：统计学
INSERT INTO course (major_id, name, description, difficulty, semester, category, sort_order)
SELECT m.id, c.name, c.description, c.difficulty, c.semester, c.category, c.sort_order
FROM major m
CROSS JOIN (
    SELECT '数学分析' AS name, '极限、连续、微分、积分与级数理论' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 1 AS sort_order
    UNION ALL SELECT '高等代数' AS name, '多项式、矩阵、线性空间与线性变换' AS description, 'BEGINNER' AS difficulty, '大一上' AS semester, '专业基础' AS category, 2 AS sort_order
    UNION ALL SELECT '概率论' AS name, '随机事件、随机变量、极限定理与随机过程初步' AS description, 'INTERMEDIATE' AS difficulty, '大一下' AS semester, '专业基础' AS category, 3 AS sort_order
    UNION ALL SELECT '数理统计' AS name, '抽样分布、参数估计与假设检验' AS description, 'INTERMEDIATE' AS difficulty, '大一下' AS semester, '专业核心' AS category, 4 AS sort_order
    UNION ALL SELECT '回归分析' AS name, '线性回归模型、诊断与预测' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 5 AS sort_order
    UNION ALL SELECT '抽样技术与调查' AS name, '抽样方法、抽样误差与调查设计' AS description, 'INTERMEDIATE' AS difficulty, '大二上' AS semester, '专业核心' AS category, 6 AS sort_order
    UNION ALL SELECT '多元统计分析' AS name, '主成分、因子、聚类与判别分析' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 7 AS sort_order
    UNION ALL SELECT '非参数统计' AS name, '秩统计、符号检验与分布自由推断' AS description, 'INTERMEDIATE' AS difficulty, '大二下' AS semester, '专业核心' AS category, 8 AS sort_order
    UNION ALL SELECT '时间序列分析' AS name, '平稳序列、ARIMA 模型与预测' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '专业核心' AS category, 9 AS sort_order
    UNION ALL SELECT '随机过程' AS name, '马尔可夫链、泊松过程与布朗运动' AS description, 'ADVANCED' AS difficulty, '大三上' AS semester, '专业核心' AS category, 10 AS sort_order
    UNION ALL SELECT '统计计算与 R 语言' AS name, '数值优化、蒙特卡洛与 R 编程实战' AS description, 'INTERMEDIATE' AS difficulty, '大三上' AS semester, '实践教学' AS category, 11 AS sort_order
    UNION ALL SELECT '贝叶斯统计' AS name, '先验后验、MCMC 与贝叶斯建模' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '专业选修' AS category, 12 AS sort_order
    UNION ALL SELECT '数据挖掘' AS name, '分类、回归、聚类与模型评估' AS description, 'ADVANCED' AS difficulty, '大三下' AS semester, '前沿拓展' AS category, 13 AS sort_order
) c
WHERE m.name IN ('统计学')
  AND NOT EXISTS (
    SELECT 1 FROM course x WHERE x.major_id = m.id AND x.name = c.name
  );

UPDATE course SET description = '极限、连续、微分、积分与级数理论', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 1 WHERE name = '数学分析' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '多项式、矩阵、线性空间与线性变换', difficulty = 'BEGINNER', semester = '大一上', category = '专业基础', sort_order = 2 WHERE name = '高等代数' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '随机事件、随机变量、极限定理与随机过程初步', difficulty = 'INTERMEDIATE', semester = '大一下', category = '专业基础', sort_order = 3 WHERE name = '概率论' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '抽样分布、参数估计与假设检验', difficulty = 'INTERMEDIATE', semester = '大一下', category = '专业核心', sort_order = 4 WHERE name = '数理统计' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '线性回归模型、诊断与预测', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 5 WHERE name = '回归分析' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '抽样方法、抽样误差与调查设计', difficulty = 'INTERMEDIATE', semester = '大二上', category = '专业核心', sort_order = 6 WHERE name = '抽样技术与调查' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '主成分、因子、聚类与判别分析', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 7 WHERE name = '多元统计分析' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '秩统计、符号检验与分布自由推断', difficulty = 'INTERMEDIATE', semester = '大二下', category = '专业核心', sort_order = 8 WHERE name = '非参数统计' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '平稳序列、ARIMA 模型与预测', difficulty = 'INTERMEDIATE', semester = '大三上', category = '专业核心', sort_order = 9 WHERE name = '时间序列分析' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '马尔可夫链、泊松过程与布朗运动', difficulty = 'ADVANCED', semester = '大三上', category = '专业核心', sort_order = 10 WHERE name = '随机过程' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '数值优化、蒙特卡洛与 R 编程实战', difficulty = 'INTERMEDIATE', semester = '大三上', category = '实践教学', sort_order = 11 WHERE name = '统计计算与 R 语言' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '先验后验、MCMC 与贝叶斯建模', difficulty = 'ADVANCED', semester = '大三下', category = '专业选修', sort_order = 12 WHERE name = '贝叶斯统计' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
UPDATE course SET description = '分类、回归、聚类与模型评估', difficulty = 'ADVANCED', semester = '大三下', category = '前沿拓展', sort_order = 13 WHERE name = '数据挖掘' AND major_id IN (SELECT id FROM major WHERE name IN ('统计学'));
