<template>
  <div class="growth-page">
    <div class="page-hero">
      <h1><el-icon><DataAnalysis /></el-icon> AI动态规划</h1>
      <p>记录每天学习，AI分析并动态调整你的成长计划</p>
    </div>

    <!-- 标签切换 -->
    <div class="tab-bar">
      <div class="tab-item" :class="{ active: tab === 'plan' }" @click="tab = 'plan'">
        <el-icon><Calendar /></el-icon> 学习计划
      </div>
      <div class="tab-item" :class="{ active: tab === 'archive' }" @click="switchToArchive">
        <el-icon><FolderOpened /></el-icon> 成长档案
      </div>
    </div>

    <!-- 图片拍照录入：只在成长档案页出现 -->
    <ImageRecordImport v-if="tab === 'archive'" @saved="reloadArchive" />

    <!-- 学习计划视图 -->
    <template v-if="tab === 'plan'">
      <!-- 今日学习计划：放在最上方，不用翻长列表；支持 AI 规划，也支持学生自己规划 -->
      <el-card shadow="never" class="today-card">
        <template #header>
          <div class="card-head">
            <el-icon><Edit /></el-icon>
            <span>今日学习计划</span>
            <span class="today-date">{{ todayLabel }}</span>
            <span class="head-spacer"></span>
            <el-button type="primary" size="small" round @click="handleGenerate" :loading="generating">
              {{ todayPlans.length ? '🔄 AI 重新规划' : '✨ AI 帮我规划' }}
            </el-button>
          </div>
        </template>

        <div v-if="todayPlans.length" class="today-plan-list">
          <div class="tp-item" v-for="p in todayPlans" :key="p.id" :class="{ done: p.completed }">
            <el-checkbox :model-value="p.completed" @change="togglePlanDone(p)" />
            <template v-if="editingPlanId === p.id">
              <el-input v-model="editingContent" size="small" class="edit-input" @keyup.enter="saveEdit(p)" />
              <el-button size="small" type="primary" text @click="saveEdit(p)">保存</el-button>
              <el-button size="small" text @click="cancelEdit">取消</el-button>
            </template>
            <template v-else>
              <span class="tp-content">{{ p.content }}</span>
              <span class="src-tag" :class="p.source === 'SELF' ? 'self' : 'ai'">{{ p.source === 'SELF' ? '我的规划' : 'AI 规划' }}</span>
              <span class="tp-actions">
                <el-button size="small" text :icon="Edit" @click="startEdit(p)" />
                <el-button size="small" text :icon="Delete" @click="removePlan(p)" />
              </span>
            </template>
          </div>
        </div>
        <div v-else class="today-empty">
          今天还没有学习计划：可以让 AI 根据你的画像生成，也可以自己规划今天要学什么。
        </div>

        <div class="today-add">
          <el-input
            v-model="newTodayContent"
            placeholder="自己规划今日任务，例如：完成高数第三章课后习题（回车添加）"
            size="default"
            maxlength="200"
            clearable
            @keyup.enter="handleAddTodayPlan"
          />
          <el-button type="primary" plain size="default" :loading="addingPlan" @click="handleAddTodayPlan">
            <el-icon><Plus /></el-icon> 添加我的计划
          </el-button>
        </div>
        <p class="today-tip">
          提示：AI 规划后你可以编辑或删除任意一条；你自己添加的计划在「AI 重新规划」时会保留。
        </p>
      </el-card>

      <!-- 今日学习打卡 -->
      <div class="checkin-section">
        <el-card shadow="never" class="checkin-card">
          <template #header><div class="card-head"><el-icon><Edit /></el-icon> 今日学习打卡</div></template>
          <div class="checkin-form">
            <el-input v-model="recordContent" placeholder="学了什么？" size="large" />
            <div class="checkin-row">
              <el-input-number v-model="recordMinutes" :min="5" :max="480" :step="5" size="large" />
              <span class="checkin-unit">分钟</span>
              <el-select v-model="recordCourseId" :placeholder="courseOptions.length ? '课程' : '暂无课程数据'" size="large" style="width:180px" filterable>
                <el-option-group v-if="proCourseOptions.length" label="专业课程">
                  <el-option v-for="c in proCourseOptions" :key="c.id" :label="c.name" :value="c.id" />
                </el-option-group>
                <el-option-group v-if="generalCourseOptions.length" label="通识课程">
                  <el-option v-for="c in generalCourseOptions" :key="c.id" :label="c.name" :value="c.id" />
                </el-option-group>
              </el-select>
              <el-button type="primary" size="large" @click="handleCheckin" :loading="checkingIn">打卡</el-button>
            </div>
          </div>
        </el-card>
      </div>

      <div class="analysis-panel" v-if="analysis">
        <div class="analysis-card" :class="analysis.mood">
          <div class="analysis-emoji">{{ analysis.mood === 'excellent' ? '🔥' : analysis.mood === 'good' ? '👍' : '💪' }}</div>
          <div class="analysis-info">
            <h3>AI学习分析</h3>
            <p>{{ analysis.consistency }}</p>
            <div class="analysis-stats">
              <span>📊 {{ analysis.totalMinutes }}分钟</span>
              <span>📚 {{ analysis.coursesCovered }}门</span>
              <span>📝 {{ analysis.recordCount }}条</span>
            </div>
            <p class="analysis-suggest">{{ analysis.suggestion }}</p>
          </div>
        </div>
      </div>

      <!-- 打卡日历 + 所选日期详情：用月历代替长列表，点某一天再看当天记录与学习计划 -->
      <div class="calendar-layout">
        <el-card shadow="never" class="calendar-card">
          <template #header>
            <div class="cal-head">
              <span class="cal-title">学习日历</span>
              <div class="cal-nav">
                <el-button text size="small" :icon="ArrowLeft" @click="changeMonth(-1)" />
                <span class="cal-ym">{{ calYear }}年{{ calMonth }}月</span>
                <el-button text size="small" :icon="ArrowRight" @click="changeMonth(1)" />
                <el-button size="small" text type="primary" @click="goToday">今天</el-button>
              </div>
            </div>
          </template>
          <div class="cal-weekdays">
            <span v-for="w in weekdays" :key="w">{{ w }}</span>
          </div>
          <div class="cal-grid">
            <div
              v-for="cell in calCells"
              :key="cell.key"
              class="cal-cell"
              :class="{
                empty: cell.empty,
                today: cell.isToday,
                selected: !cell.empty && cell.date === selectedDate,
                has: !cell.empty && (cell.checkinCount > 0 || cell.planCount > 0)
              }"
              @click="selectDay(cell)"
            >
              <template v-if="!cell.empty">
                <span class="cal-day">{{ cell.day }}</span>
                <span class="cal-mark" v-if="cell.minutes > 0">{{ calMinutesText(cell.minutes) }}</span>
                <span class="cal-mark plan" v-else-if="cell.planCount > 0">计划{{ cell.planCount }}</span>
              </template>
            </div>
          </div>
          <div class="cal-foot">
            <span class="leg"><i class="dot checkin"></i>打卡时长</span>
            <span class="leg"><i class="dot plan"></i>有学习计划</span>
            <span class="cal-sum">本月打卡 {{ calendar?.monthCheckins || 0 }} 条 · {{ calendar?.monthMinutes || 0 }} 分钟</span>
          </div>
        </el-card>

        <!-- 选中日期详情 -->
        <el-card shadow="never" class="day-card-panel">
          <template #header>
            <div class="card-head">
              <el-icon><Calendar /></el-icon>
              <span>{{ selectedTitle }}</span>
              <span class="day-summary">
                <template v-if="selectedDay.checkinCount">
                  打卡 {{ selectedDay.checkinCount }} 条 · {{ selectedDay.minutes }} 分钟
                </template>
                <template v-else>当天暂无打卡</template>
              </span>
            </div>
          </template>

          <div class="dp-section">
            <div class="dp-title">当日打卡记录</div>
            <div v-if="selectedDay.checkins.length" class="dp-list">
              <div class="dp-checkin" v-for="c in selectedDay.checkins" :key="c.id">
                <div class="dpc-top">
                  <span class="dpc-time">{{ c.clock }}</span>
                  <span class="record-course" v-if="c.courseName">{{ c.courseName }}</span>
                  <span class="dpc-min">{{ c.minutes }} 分钟</span>
                </div>
                <div class="dpc-content">{{ c.content }}</div>
              </div>
            </div>
            <div v-else class="dp-empty">这一天还没有打卡记录</div>
          </div>

          <div class="dp-section">
            <div class="dp-title">
              当日学习计划
              <span class="dp-hint" v-if="canEditSelected && selectedDate === today">可在上方「今日学习计划」里编辑或添加</span>
            </div>
            <div v-if="selectedDay.plans.length" class="dp-list">
              <div class="tp-item" v-for="p in selectedDay.plans" :key="'d' + p.id" :class="{ done: p.completed }">
                <el-checkbox v-if="canEditSelected" :model-value="p.completed" @change="togglePlanDone(p)" />
                <template v-if="editingPlanId === p.id">
                  <el-input v-model="editingContent" size="small" class="edit-input" @keyup.enter="saveEdit(p)" />
                  <el-button size="small" type="primary" text @click="saveEdit(p)">保存</el-button>
                  <el-button size="small" text @click="cancelEdit">取消</el-button>
                </template>
                <template v-else>
                  <span class="tp-content">{{ p.content }}</span>
                  <span class="src-tag" :class="p.source === 'SELF' ? 'self' : 'ai'">{{ p.source === 'SELF' ? '我的规划' : 'AI 规划' }}</span>
                  <span class="tp-actions" v-if="canEditSelected">
                    <el-button size="small" text :icon="Edit" @click="startEdit(p)" />
                    <el-button size="small" text :icon="Delete" @click="removePlan(p)" />
                  </span>
                </template>
              </div>
            </div>
            <div v-else class="dp-empty">
              {{ canEditSelected ? '这一天还没有安排学习计划，可以在下面自己添加' : '这一天没有学习计划' }}
            </div>

            <div class="dp-add" v-if="canEditSelected && selectedDate !== today">
              <el-input
                v-model="newDayContent"
                size="small"
                placeholder="给这一天添加学习计划（回车添加）"
                maxlength="200"
                @keyup.enter="handleAddDayPlan"
              />
              <el-button size="small" type="primary" plain :loading="addingPlan" @click="handleAddDayPlan">添加</el-button>
            </div>
          </div>
        </el-card>
      </div>
    </template>

    <!-- 成长档案视图 -->
    <template v-if="tab === 'archive'">
      <!-- 统计卡片 -->
      <div class="archive-stats">
        <div class="a-stat"><span class="a-num">{{ archive?.totalStudyMinutes || 0 }}</span><span class="a-label">学习分钟</span></div>
        <div class="a-stat"><span class="a-num">{{ archive?.coursesLearned || 0 }}</span><span class="a-label">已学课程</span></div>
        <div class="a-stat"><span class="a-num">{{ archive?.totalRecords || 0 }}</span><span class="a-label">成长记录</span></div>
      </div>

      <!-- 添加记录 -->
      <el-card shadow="never" class="add-record-card">
        <template #header><div class="card-head"><el-icon><Plus /></el-icon> 添加记录</div></template>
        <div class="add-form">
          <el-select v-model="newType" placeholder="类型" size="default" style="width:140px">
            <el-option label="🏆 竞赛" value="COMPETITION" />
            <el-option label="💻 项目" value="PROJECT" />
            <el-option label="📜 证书" value="CERTIFICATE" />
            <el-option label="💼 实习" value="INTERNSHIP" />
            <el-option label="🎖 获奖" value="AWARD" />
          </el-select>
          <el-input v-model="newTitle" placeholder="标题（如：XX竞赛省级二等奖）" size="default" />
          <el-input v-model="newDesc" placeholder="描述（可选）" size="default" />
          <el-button type="primary" size="default" @click="handleAdd" :loading="adding">添加</el-button>
        </div>
      </el-card>

      <!-- 分类展示 -->
      <div class="archive-records" v-if="archive?.records">
        <div class="archive-group" v-for="(items, type) in archive.records" :key="type">
          <div class="group-header">
            <span class="group-icon">{{ typeIcon(type) }}</span>
            <span class="group-name">{{ typeLabel(type) }}</span>
            <span class="group-count">{{ items.length }}项</span>
          </div>
          <div class="group-items">
            <div class="g-item" v-for="item in items" :key="item.id">
              <span class="gi-title">{{ item.title }}</span>
              <span class="gi-desc" v-if="item.description">{{ item.description }}</span>
              <span class="gi-date">{{ item.date }}</span>
            </div>
          </div>
        </div>
      </div>
      <el-empty v-else description="还没有成长记录，开始添加吧" :image-size="60" />
    </template>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { DataAnalysis, Edit, Calendar, FolderOpened, Plus, Delete, ArrowLeft, ArrowRight } from '@element-plus/icons-vue'
import {
  getStudyPlanApi, generateStudyPlanApi, recordStudyApi,
  getStudyCalendarApi, addStudyPlanItemApi, updateStudyPlanItemApi, deleteStudyPlanItemApi
} from '../api/studyplan'
import { getArchiveApi, addGrowthRecordApi } from '../api/growth'
import ImageRecordImport from '../components/ImageRecordImport.vue'
import { getProfileApi } from '../api/profile'
import { getCoursesApi } from '../api/course'
import { ElMessage, ElMessageBox } from 'element-plus'

function pad2(n) { return String(n).padStart(2, '0') }
function localDateStr(d) { return `${d.getFullYear()}-${pad2(d.getMonth() + 1)}-${pad2(d.getDate())}` }
const now = new Date()
const today = localDateStr(now)

const tab = ref('plan')
const allPlans = ref([])
const calendar = ref(null)
const calYear = ref(now.getFullYear())
const calMonth = ref(now.getMonth() + 1)
const selectedDate = ref(today)
const analysis = ref(null)
const archive = ref(null)
const generating = ref(false)
const checkingIn = ref(false)
const adding = ref(false)
const addingPlan = ref(false)
const recordContent = ref('')
const recordMinutes = ref(30)
const recordCourseId = ref(null)
const newTodayContent = ref('')
const newDayContent = ref('')
const editingPlanId = ref(null)
const editingContent = ref('')
const newType = ref('COMPETITION')
const newTitle = ref('')
const newDesc = ref('')

const weekdays = ['一', '二', '三', '四', '五', '六', '日']

// 今日学习计划：来自 /study-plan（今天起 7 天），只取今天
const todayPlans = computed(() => allPlans.value.filter(p => p.date === today))

// 所选日期的详情（没有数据时给空结构，模板不用到处判空）
const selectedDay = computed(() => {
  const d = calendar.value?.days?.[selectedDate.value]
  return d || { checkins: [], plans: [], minutes: 0, checkinCount: 0 }
})
// 今天和未来可以自己规划；过去的日期只读
const canEditSelected = computed(() => selectedDate.value >= today)

const weekdayNames = ['日', '一', '二', '三', '四', '五', '六']
function dateTitle(dateStr) {
  const [y, m, d] = dateStr.split('-').map(Number)
  const dt = new Date(y, m - 1, d)
  const week = weekdayNames[dt.getDay()]
  return `${m}月${d}日 周${week}${dateStr === today ? ' · 今天' : ''}`
}
const todayLabel = computed(() => dateTitle(today))
const selectedTitle = computed(() => dateTitle(selectedDate.value))

// 月历格子：周一开头，补齐前后空格
const calCells = computed(() => {
  const y = calYear.value
  const m = calMonth.value
  const first = new Date(y, m - 1, 1)
  const offset = (first.getDay() + 6) % 7 // 周一=0
  const daysInMonth = new Date(y, m, 0).getDate()
  const cells = []
  for (let i = 0; i < offset; i++) cells.push({ empty: true, key: 'lead' + i })
  for (let d = 1; d <= daysInMonth; d++) {
    const date = `${y}-${pad2(m)}-${pad2(d)}`
    const info = calendar.value?.days?.[date]
    cells.push({
      key: date,
      date,
      day: d,
      isToday: date === today,
      minutes: info?.minutes || 0,
      checkinCount: info?.checkinCount || 0,
      planCount: info?.plans?.length || 0
    })
  }
  while (cells.length % 7 !== 0) cells.push({ empty: true, key: 'tail' + cells.length })
  return cells
})

// 打卡课程下拉：来自学生本人专业的真实课程（后端 /courses?majorId=，专业课已排在通识课前）
const courseOptions = ref([])
// 下拉按「专业课程 / 通识课程」分组，避免公共课与专业课混在一起显得与专业不相关
const proCourseOptions = computed(() => courseOptions.value.filter(c => !isGeneralCourse(c)))
const generalCourseOptions = computed(() => courseOptions.value.filter(c => isGeneralCourse(c)))
function isGeneralCourse(c) {
  const cat = c.category || ''
  return cat.startsWith('通识') || cat === '综合实践'
}

async function loadCourses() {
  try {
    const profile = (await getProfileApi()).data
    const majorId = profile?.majorId
    if (!majorId) return
    const list = (await getCoursesApi(majorId)).data || []
    courseOptions.value = list.map(c => ({ id: c.id, name: c.name, category: c.category || '' }))
    if (courseOptions.value.length && recordCourseId.value == null) {
      recordCourseId.value = courseOptions.value[0].id
    }
  } catch (e) {
    // 课程拉取失败时保持空列表，不回落任何写死的课程名
  }
}

async function loadPlan() {
  try { allPlans.value = (await getStudyPlanApi()).data || [] } catch (e) {}
}
async function loadCalendar() {
  try { calendar.value = (await getStudyCalendarApi(calYear.value, calMonth.value)).data } catch (e) {}
}
async function refreshPlanData() {
  await Promise.all([loadPlan(), loadCalendar()])
}

// 日历格子里只放得下 3~4 个字：不足 1 小时显示「X分」，否则折算成「X时」，避免撑破格子
function calMinutesText(minutes) {
  if (minutes < 60) return minutes + '分'
  return Math.round(minutes / 60) + '时'
}
function typeIcon(t) {
  return { COMPETITION:'🏆', PROJECT:'💻', CERTIFICATE:'📜', INTERNSHIP:'💼', AWARD:'🎖' }[t] || '📌'
}
function typeLabel(t) {
  return { COMPETITION:'竞赛经历', PROJECT:'项目经历', CERTIFICATE:'证书', INTERNSHIP:'实习经历', AWARD:'获奖记录' }[t] || t
}

function changeMonth(delta) {
  let y = calYear.value
  let m = calMonth.value + delta
  if (m < 1) { m = 12; y -= 1 }
  if (m > 12) { m = 1; y += 1 }
  calYear.value = y
  calMonth.value = m
  loadCalendar()
}
function goToday() {
  calYear.value = now.getFullYear()
  calMonth.value = now.getMonth() + 1
  selectedDate.value = today
  loadCalendar()
}
function selectDay(cell) {
  if (cell.empty) return
  selectedDate.value = cell.date
  cancelEdit()
}

onMounted(async () => {
  await Promise.all([loadPlan(), loadCalendar(), loadCourses()])
})

async function switchToArchive() {
  tab.value = 'archive'
  // 每次切换都重新拉取，打卡后的学习时长/课程数才能立刻反映到统计卡片
  try { archive.value = (await getArchiveApi()).data } catch (e) {}
}

/** 图片识别入库后刷新档案统计 */
async function reloadArchive() {
  try { archive.value = (await getArchiveApi()).data } catch (e) {}
}

async function handleGenerate() {
  generating.value = true
  try {
    await generateStudyPlanApi(7)
    await refreshPlanData()
    ElMessage.success('AI 学习计划已更新，你自己添加的计划会保留')
  } catch (e) {
    if (!/档案|初始化/.test(e?.message || '')) ElMessage.error('生成失败')
  } finally { generating.value = false }
}

async function handleCheckin() {
  if (!recordContent.value.trim()) { ElMessage.warning('请输入学习内容'); return }
  checkingIn.value = true
  try {
    const payload = { content: recordContent.value, minutes: recordMinutes.value }
    // 没有可选课程时不传 courseId，避免把计算机方向的课程 id 记到别的专业上
    if (recordCourseId.value != null) payload.courseId = recordCourseId.value
    const res = await recordStudyApi(payload)
    analysis.value = res.data
    recordContent.value = ''
    ElMessage.success('打卡成功')
    // 打卡后刷新日历与今日计划，刚提交的记录立刻出现在今天格子里
    await refreshPlanData()
  } catch (e) {} finally { checkingIn.value = false }
}

async function handleAddTodayPlan() {
  const content = newTodayContent.value.trim()
  if (!content) { ElMessage.warning('请输入计划内容'); return }
  addingPlan.value = true
  try {
    await addStudyPlanItemApi({ date: today, content })
    newTodayContent.value = ''
    ElMessage.success('已添加你的学习计划')
    await refreshPlanData()
  } catch (e) {} finally { addingPlan.value = false }
}

async function handleAddDayPlan() {
  const content = newDayContent.value.trim()
  if (!content) { ElMessage.warning('请输入计划内容'); return }
  addingPlan.value = true
  try {
    await addStudyPlanItemApi({ date: selectedDate.value, content })
    newDayContent.value = ''
    ElMessage.success('已添加到当天的学习计划')
    await refreshPlanData()
  } catch (e) {} finally { addingPlan.value = false }
}

async function togglePlanDone(p) {
  try {
    await updateStudyPlanItemApi(p.id, { completed: !p.completed })
    await refreshPlanData()
  } catch (e) {}
}

function startEdit(p) {
  editingPlanId.value = p.id
  editingContent.value = p.content
}
function cancelEdit() {
  editingPlanId.value = null
  editingContent.value = ''
}
async function saveEdit(p) {
  const content = editingContent.value.trim()
  if (!content) { ElMessage.warning('计划内容不能为空'); return }
  try {
    await updateStudyPlanItemApi(p.id, { content })
    cancelEdit()
    ElMessage.success('计划已修改')
    await refreshPlanData()
  } catch (e) {}
}
async function removePlan(p) {
  try {
    await ElMessageBox.confirm(`确定删除这条学习计划吗？\n「${p.content}」`, '删除计划', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch (e) {
    return // 用户取消
  }
  try {
    await deleteStudyPlanItemApi(p.id)
    ElMessage.success('已删除')
    await refreshPlanData()
  } catch (e) {}
}

async function handleAdd() {
  if (!newTitle.value.trim()) { ElMessage.warning('请输入标题'); return }
  adding.value = true
  try {
    await addGrowthRecordApi({ recordType: newType.value, title: newTitle.value, description: newDesc.value, recordDate: today })
    newTitle.value = ''; newDesc.value = ''; ElMessage.success('添加成功')
    archive.value = (await getArchiveApi()).data
  } catch (e) {} finally { adding.value = false }
}
</script>

<style scoped>
.growth-page { max-width: 900px; margin: 0 auto; }
.page-hero { text-align: center; padding: 36px 0 20px; }
.page-hero h1 { font-size: 26px; font-weight: 700; display: flex; align-items: center; justify-content: center; gap: 10px; }
.page-hero p { color: var(--text-secondary); margin-top: 6px; font-size: 14px; }

.tab-bar { display: flex; justify-content: center; gap: 4px; margin-bottom: 24px; background: rgba(255,255,255,.04); border-radius: 12px; padding: 4px; width: fit-content; margin-left: auto; margin-right: auto; }
.tab-item { display: flex; align-items: center; gap: 6px; padding: 10px 22px; border-radius: 10px; cursor: pointer; font-size: 14px; font-weight: 500; color: var(--text-secondary); transition: all .2s; }
.tab-item.active { background:var(--glass); color: var(--primary); box-shadow: var(--shadow-sm); }

.card-head { display: flex; align-items: center; gap: 8px; font-size: 16px; font-weight: 600; flex-wrap: wrap; }
.head-spacer { flex: 1; }
.today-date { font-size: 12px; font-weight: 400; color: var(--text-muted); margin-left: 4px; }

/* 今日学习计划 */
.today-card { margin-bottom: 18px; }
.today-plan-list { display: flex; flex-direction: column; gap: 8px; }
.tp-item { display: flex; align-items: center; gap: 10px; padding: 8px 12px; border: 1px solid var(--border); border-radius: 8px; background: var(--glass); }
.tp-item.done .tp-content { text-decoration: line-through; color: var(--text-muted); }
.tp-content { flex: 1; font-size: 14px; color: var(--text-primary); word-break: break-word; line-height: 1.5; }
.src-tag { font-size: 11px; padding: 1px 8px; border-radius: 999px; white-space: nowrap; flex-shrink: 0; }
.src-tag.ai { color: var(--signal); background: rgba(var(--signal-rgb),.10); border: 1px solid rgba(var(--signal-rgb),.25); }
.src-tag.self { color: #F5A524; background: rgba(245,165,36,.10); border: 1px solid rgba(245,165,36,.28); }
.tp-actions { display: flex; align-items: center; flex-shrink: 0; }
.tp-actions :deep(.el-button) { padding: 4px; height: auto; color: var(--text-muted); }
.tp-actions :deep(.el-button:hover) { color: var(--primary); }
.edit-input { flex: 1; }
.today-empty { font-size: 13px; color: var(--text-muted); padding: 6px 2px 10px; line-height: 1.7; }
.today-add { display: flex; gap: 10px; margin-top: 10px; }
.today-add .el-input { flex: 1; }
.today-tip { margin-top: 8px; font-size: 12px; color: var(--text-muted); line-height: 1.6; }

.checkin-section { margin-bottom: 18px; }
.checkin-form { display: flex; flex-direction: column; gap: 14px; }
.checkin-row { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.checkin-unit { font-size: 14px; color: var(--text-secondary); }

.analysis-panel { margin-bottom: 18px; }
.analysis-card { display: flex; gap: 20px; padding: 20px; border-radius: var(--radius-lg); border: 1px solid var(--border); }
.analysis-card.excellent { background: rgba(0,210,160,.06); border-color: rgba(0,210,160,.2); }
.analysis-card.good { background: rgba(var(--signal-rgb),.04); border-color: rgba(var(--signal-rgb),.12); }
.analysis-card.needs_effort { background: rgba(254,202,87,.06); border-color: rgba(254,202,87,.2); }
.analysis-emoji { font-size: 42px; }
.analysis-info h3 { font-size: 15px; margin-bottom: 4px; }
.analysis-stats { display: flex; gap: 16px; margin: 8px 0; font-size: 13px; }
.analysis-suggest { background: rgba(255,255,255,.05); padding: 8px 12px; border-radius: 8px; font-size: 13px; color: var(--primary); }

/* 日历 + 当日详情 */
.calendar-layout { display: grid; grid-template-columns: 340px 1fr; gap: 16px; align-items: start; }
.calendar-card :deep(.el-card__body), .day-card-panel :deep(.el-card__body) { padding: 14px 16px; }
.cal-head { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.cal-title { font-size: 14px; font-weight: 600; color: var(--text-primary); }
.cal-nav { display: flex; align-items: center; gap: 2px; }
.cal-nav :deep(.el-button) { padding: 4px 6px; }
.cal-ym { font-size: 13px; font-weight: 600; min-width: 82px; text-align: center; color: var(--text-primary); }
.cal-weekdays { display: grid; grid-template-columns: repeat(7, 1fr); margin-bottom: 4px; }
.cal-weekdays span { text-align: center; font-size: 11px; color: var(--text-muted); padding: 4px 0; }
.cal-grid { display: grid; grid-template-columns: repeat(7, 1fr); gap: 3px; }
.cal-cell {
  height: 46px; border-radius: 8px; display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 1px; cursor: pointer; border: 1px solid transparent; transition: all .15s; position: relative;
}
.cal-cell.empty { cursor: default; }
.cal-cell:not(.empty):hover { background: rgba(255,255,255,.05); }
.cal-cell.has { background: rgba(var(--signal-rgb),.05); }
.cal-cell.today .cal-day { color: var(--signal); font-weight: 700; }
.cal-cell.today { border-color: rgba(var(--signal-rgb),.35); }
.cal-cell.selected { background: rgba(var(--signal-rgb),.16); border-color: var(--signal); }
.cal-day { font-size: 13px; color: var(--text-primary); line-height: 1.1; }
.cal-mark { font-size: 9.5px; line-height: 1.1; color: #6EC6FF; white-space: nowrap; }
.cal-mark.plan { color: var(--signal); }
.cal-foot { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; margin-top: 10px; padding-top: 8px; border-top: 1px solid var(--border-soft); font-size: 11px; color: var(--text-muted); }
.leg { display: inline-flex; align-items: center; gap: 4px; }
.dot { width: 6px; height: 6px; border-radius: 50%; display: inline-block; }
.dot.checkin { background: #6EC6FF; }
.dot.plan { background: var(--signal); }
.cal-sum { margin-left: auto; }

.day-card-panel { min-height: 300px; }
.day-summary { font-size: 12px; font-weight: 400; color: var(--text-muted); margin-left: auto; }
.dp-section { margin-top: 4px; }
.dp-section + .dp-section { margin-top: 16px; padding-top: 14px; border-top: 1px solid var(--border-soft); }
.dp-title { font-size: 13px; font-weight: 600; color: var(--text-secondary); margin-bottom: 10px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.dp-hint { font-size: 11px; font-weight: 400; color: var(--text-muted); }
.dp-list { display: flex; flex-direction: column; gap: 8px; }
.dp-checkin { padding: 8px 12px; border: 1px solid var(--border); border-radius: 8px; background: var(--glass); }
.dpc-top { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 4px; }
.dpc-time { font-size: 12px; color: var(--text-muted); }
.dpc-min { font-size: 12px; color: var(--text-secondary); margin-left: auto; }
.dpc-content { font-size: 13.5px; color: var(--text-primary); word-break: break-word; line-height: 1.5; }
.record-course { font-size: 12px; color: var(--primary); background: rgba(var(--signal-rgb),.12); padding: 2px 8px; border-radius: 999px; }
.dp-empty { font-size: 12.5px; color: var(--text-muted); padding: 8px 0; }
.dp-add { display: flex; gap: 8px; margin-top: 10px; }
.dp-add .el-input { flex: 1; }

.archive-stats { display: flex; justify-content: center; gap: 40px; margin-bottom: 24px; }
.a-stat { text-align: center; }
.a-num { display: block; font-size: 28px; font-weight: 700; color: var(--primary); }
.a-label { display: block; font-size: 12px; color: var(--text-muted); }

.add-record-card { margin-bottom: 24px; }
.add-form { display: flex; gap: 10px; align-items: center; }
.add-form .el-input { flex: 1; }

.archive-records { display: flex; flex-direction: column; gap: 20px; }
.archive-group { background:var(--glass); border-radius: var(--radius); border: 1px solid var(--border); overflow: hidden; }
.group-header { display: flex; align-items: center; gap: 10px; padding: 14px 18px; background: rgba(255,255,255,.02); border-bottom: 1px solid var(--border); }
.group-icon { font-size: 18px; }
.group-name { font-weight: 600; font-size: 15px; }
.group-count { margin-left: auto; font-size: 12px; color: var(--text-muted); }
.group-items { padding: 8px 18px; }
.g-item { display: flex; align-items: center; gap: 14px; padding: 12px 0; border-bottom: 1px solid var(--slate-50); font-size: 14px; }
.g-item:last-child { border-bottom: none; }
.gi-title { font-weight: 500; min-width: 200px; }
.gi-desc { color: var(--text-muted); flex: 1; font-size: 13px; }
.gi-date { color: var(--text-muted); font-size: 12px; }

@media (max-width: 820px) {
  .calendar-layout { grid-template-columns: 1fr; }
  .today-add { flex-direction: column; }
  .add-form { flex-wrap: wrap; }
}
</style>
