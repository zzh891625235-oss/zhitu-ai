<template>
  <div class="comp-page">
    <div class="page-hero">
      <h1><el-icon><TrophyBase /></el-icon> 竞赛中心</h1>
      <p>发现适合你的比赛，AI智能推荐参赛计划</p>
    </div>

    <!-- 标签切换 -->
    <div class="tab-bar">
      <div class="tab-item" :class="{ active: activeTab === 'all' }" @click="activeTab = 'all'">
        <el-icon><List /></el-icon> 全部竞赛
      </div>
      <div class="tab-item" :class="{ active: activeTab === 'ai' }" @click="switchToAI">
        <el-icon><MagicStick /></el-icon> AI智能推荐
        <span class="tab-badge" v-if="recommendations.length">{{ recommendations.length }}</span>
      </div>
    </div>

    <!-- 已加入规划的竞赛：给出明确去向，点一下即可去四年规划页查看 -->
    <div class="joined-bar" v-if="joinedList.length">
      <el-icon><TrophyBase /></el-icon>
      <span class="jb-text">你已把 <strong>{{ joinedList.length }}</strong> 个竞赛加入 AI 成长规划</span>
      <span class="jb-chips">
        <span class="jb-chip" v-for="j in joinedList.slice(0, 3)" :key="j.competitionId">{{ j.name }} · {{ j.gradeLabel }}</span>
        <span class="jb-more" v-if="joinedList.length > 3">等 {{ joinedList.length }} 个</span>
      </span>
      <el-button size="small" type="primary" plain @click="$router.push('/home/plan')">
        查看 AI 大学四年规划 <el-icon><ArrowRight /></el-icon>
      </el-button>
    </div>

    <!-- 报名直达横幅：一眼看到有多少场正在报名，并可一键只看报名中 -->
    <div class="reg-bar">
      <div class="reg-bar-main">
        <span class="reg-live-dot"></span>
        <strong>{{ openCount }} 场</strong> 赛事正在报名
        <span class="reg-bar-sub">点卡片下方按钮，直达官方报名系统或本校报名通知</span>
      </div>
      <div class="reg-bar-switch">
        <el-switch v-model="onlyOpen" size="small" />
        <span>只看报名中</span>
      </div>
    </div>

    <!-- 全部竞赛视图 -->
    <template v-if="activeTab === 'all'">
      <div class="filter-bar">
        <el-input v-model="searchText" placeholder="搜索竞赛..." :prefix-icon="Search" clearable class="search-input" />
        <el-select v-model="filterType" placeholder="竞赛类型" clearable>
          <el-option label="全部" value="" />
          <el-option v-for="t in typeOptions" :key="t" :label="t" :value="t" />
        </el-select>
        <el-select v-model="filterDiff" placeholder="难度" clearable>
          <el-option label="入门" value="BEGINNER" />
          <el-option label="进阶" value="INTERMEDIATE" />
          <el-option label="高级" value="ADVANCED" />
        </el-select>
        <div class="major-switch" v-if="hasMajorInfo">
          <el-switch v-model="onlyMatch" size="default" />
          <span class="major-switch-label">只看对口我的专业</span>
        </div>
      </div>

      <div class="major-tip" v-if="hasMajorInfo">
        <el-icon><InfoFilled /></el-icon>
        已按你的专业「<strong>{{ myMajorName }}</strong>」筛选：{{ matchedCount }} 场对口
        <span class="tip-note">（含面向全校的比赛）</span>
        <template v-if="relatedCount">
          · 另有 {{ relatedCount }} 场同方向比赛，关闭筛选可见
        </template>
      </div>

      <div class="comp-grid">
        <div class="comp-card" v-for="comp in pagedComps" :key="comp.id" :class="'diff-' + comp.difficulty">
          <div class="card-accent" :class="'diff-' + comp.difficulty"></div>
          <div class="card-body">
            <div class="card-header-row">
              <el-tag :type="diffTag(comp.difficulty)" size="small" effect="dark" round>{{ diffLabel(comp.difficulty) }}</el-tag>
              <el-tag v-if="comp.matchLevel === 'EXACT'" type="success" size="small" effect="plain" round>对口我的专业</el-tag>
              <el-tag v-else-if="comp.matchLevel === 'OPEN'" size="small" effect="plain" round>不限专业</el-tag>
              <el-tag v-else-if="comp.matchLevel === 'RELATED'" type="info" size="small" effect="plain" round>同方向专业</el-tag>
              <el-tag v-if="comp.registrationStatus === 'OPEN'" type="success" size="small" effect="plain" round>报名中</el-tag>
              <el-tag v-else-if="comp.registrationStatus === 'CLOSED'" type="info" size="small" effect="plain" round>已截止</el-tag>
              <el-tag v-else size="small" effect="plain" round>即将开放</el-tag>
              <span class="card-type">{{ comp.type }}</span>
            </div>
            <h3 class="card-title">{{ comp.name }}</h3>
            <p class="card-desc">{{ comp.description }}</p>
            <div class="card-majors" v-if="majorList(comp).length">
              <span class="majors-label">适合专业</span>
              <span class="major-chip" v-for="m in majorList(comp).slice(0, 3)" :key="m"
                    :class="{ mine: m === myMajorName }">{{ m }}</span>
              <span class="major-more" v-if="majorList(comp).length > 3">等 {{ majorList(comp).length }} 个专业</span>
            </div>
            <div class="card-dates">
              <div class="date-item">
                <el-icon><Calendar /></el-icon>
                <div><span class="date-label">报名截止</span><span class="date-val">{{ comp.registrationEnd }}</span></div>
              </div>
              <div class="date-item">
                <el-icon><Timer /></el-icon>
                <div><span class="date-label">比赛时间</span><span class="date-val">{{ comp.competitionStart }}</span></div>
              </div>
            </div>
            <div class="countdown-bar">
              <div class="countdown-text" v-if="getDaysLeft(comp) > 0">距截止 <strong>{{ getDaysLeft(comp) }}</strong> 天</div>
              <div class="countdown-text expired" v-else>已截止</div>
              <el-progress :percentage="countdownPercent(comp)" :stroke-width="6"
                :color="getDaysLeft(comp) > 30 ? '#66BB6A' : getDaysLeft(comp) > 7 ? 'var(--amber)' : '#EF5350'" :show-text="false" />
            </div>
          </div>
          <div class="card-footer">
            <div class="footer-row">
              <el-button class="reg-btn" size="small" type="primary"
                :plain="comp.registrationStatus === 'CLOSED'"
                @click="openUrl(comp.registrationUrl)">
                {{ comp.registrationAction || '立即报名' }} <el-icon><Promotion /></el-icon>
              </el-button>
              <el-button size="small" text @click="openUrl(comp.officialUrl)">官网 <el-icon><Link /></el-icon></el-button>
              <el-button size="small" round @click="handleJoin(comp)">{{ joinedIds.includes(comp.id) ? '已加入' + gradeOf(comp.id) + ' ✓' : '加入计划' }}</el-button>
            </div>
            <div class="footer-hint">
              <el-icon><InfoFilled /></el-icon>
              {{ comp.registrationLabel || '查看报名安排' }}
              <span v-if="comp.registrationStatus === 'CLOSED'">· 本届报名已结束，可先看官网了解下一届安排</span>
              <span v-else-if="comp.registrationStatus === 'UPCOMING'">· 尚未开放，先看报名安排与备赛资料</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 分页：每页 6 张卡片，筛选条件变化自动回到第一页 -->
      <div class="page-bar" v-if="compTotal > pageSize">
        <span class="page-info">共 {{ compTotal }} 场竞赛 · 第 {{ compCurrentPage }} / {{ compPageCount }} 页</span>
        <el-pagination v-model:current-page="compCurrentPage" :page-size="pageSize" :total="compTotal"
          layout="prev, pager, next" background size="default" />
      </div>
    </template>

    <!-- AI推荐视图 -->
    <template v-if="activeTab === 'ai'">
      <div v-if="loadingRec" class="rec-loading">
        <el-icon class="loading-icon" :size="40"><Loading /></el-icon>
        <p>AI正在分析你的能力和竞赛数据...</p>
      </div>

      <div v-else-if="recommendations.length" class="rec-grid">
        <div class="rec-card" v-for="(rec, idx) in recommendations" :key="rec.competitionId">
          <div class="rec-rank">{{ idx + 1 }}</div>
          <div class="rec-body">
            <div class="rec-header">
              <h3>{{ rec.name }}</h3>
              <div class="rec-score-ring">
                <svg viewBox="0 0 80 80" width="80" height="80">
                  <circle cx="40" cy="40" r="34" fill="none" stroke="#E8ECF1" stroke-width="6"/>
                  <circle cx="40" cy="40" r="34" fill="none" :stroke="scoreColor(rec.score)"
                    stroke-width="6" stroke-linecap="round"
                    :stroke-dasharray="2 * Math.PI * 34"
                    :stroke-dashoffset="2 * Math.PI * 34 * (1 - rec.score / 100)"
                    transform="rotate(-90 40 40)" class="score-ring"/>
                </svg>
                <span class="score-num">{{ rec.score }}</span>
                <span class="score-label">匹配度</span>
              </div>
            </div>

            <div class="rec-tags">
              <el-tag :type="diffTag(rec.difficulty)" size="small">{{ diffLabel(rec.difficulty) }}</el-tag>
              <el-tag type="info" size="small">{{ rec.type }}</el-tag>
              <el-tag v-if="rec.matchLevel === 'EXACT'" type="success" size="small" effect="plain">对口我的专业</el-tag>
              <el-tag v-else-if="rec.matchLevel === 'OPEN'" size="small" effect="plain">不限专业</el-tag>
              <el-tag v-if="rec.daysLeft > 0" type="success" size="small">剩余{{ rec.daysLeft }}天</el-tag>
              <el-tag v-if="rec.registrationStatus === 'OPEN'" type="success" size="small" effect="plain">报名中</el-tag>
            </div>

            <div class="rec-reasons">
              <div class="reason-title">🎯 为什么推荐给你？</div>
              <div class="reason-item" v-for="(r, i) in rec.reasons" :key="i">
                <span class="reason-dot"></span>{{ r }}
              </div>
            </div>

            <div class="rec-action">
              <el-button size="small" type="primary" @click="openUrl(rec.registrationUrl)">
                {{ rec.registrationAction || '立即报名' }} <el-icon><Promotion /></el-icon>
              </el-button>
              <el-button size="small" text @click="openUrl(rec.officialUrl)">官网</el-button>
              <el-button size="small" round @click="handleJoin(rec)">{{ joinedIds.includes(compIdOf(rec)) ? '已加入' + gradeOf(compIdOf(rec)) + ' ✓' : '加入计划' }}</el-button>
              <span class="rec-prep">{{ rec.registrationLabel || '查看报名安排' }} · 建议准备 {{ rec.recommendDays }} 天</span>
            </div>
          </div>
        </div>
      </div>

      <el-empty v-else description="点击上方「AI智能推荐」生成个性化推荐">
        <el-button type="primary" @click="fetchRecommendations">立即生成</el-button>
      </el-empty>
    </template>

    <!-- 加入计划：先选学年，再加入 AI 大学四年规划 -->
    <el-dialog v-model="joinDialogVisible" :title="joinDialogTitle" width="480px" append-to-body>
      <div class="join-dialog" v-if="joinDialogComp">
        <p class="jd-comp">{{ joinDialogComp.name }}</p>
        <p class="jd-tip">选择要把这场竞赛放进 AI 大学四年规划的第几学年。加入后它会出现在「AI 大学四年规划」对应学年的竞赛一栏，也可以在那里随时修改或移出。</p>
        <div class="grade-picker">
          <div
            v-for="g in gradeOptions"
            :key="g.key"
            class="grade-opt"
            :class="{ active: joinGrade === g.key }"
            @click="joinGrade = g.key"
          >
            <span class="go-label">{{ g.label }}</span>
            <span class="go-desc">{{ g.desc }}</span>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button v-if="isDialogCompJoined" type="danger" text :loading="joining" @click="handleRemoveJoined">移出规划</el-button>
        <el-button @click="joinDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="joining" @click="confirmJoin">
          {{ isDialogCompJoined ? '改到所选学年' : '确认加入' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { usePagination } from '../composables/usePagination'
import { TrophyBase, Search, Calendar, Timer, List, MagicStick, Link, Loading, InfoFilled, Promotion, ArrowRight } from '@element-plus/icons-vue'
import { getCompetitionsApi, getCompetitionPlanApi, joinCompetitionPlanApi, removeCompetitionPlanApi } from '../api/competition'
import { recommendCompetitionsApi } from '../api/recommend'
import { getProfileApi } from '../api/profile'
import { ElMessage } from 'element-plus'

const route = useRoute()
const activeTab = ref('all')
// 首页「竞赛报名」快捷入口带 ?register=1 进来，直接只看正在报名的赛事
const onlyOpen = ref(route.query.register === '1')
const competitions = ref([])
const recommendations = ref([])
const loadingRec = ref(false)
const searchText = ref('')
const filterType = ref('')
const filterDiff = ref('')
// 已加入成长规划的竞赛（持久化在后端 competition_plan 表），按钮据此显示「已加入·大二 ✓」
const joinedList = ref([])
const joinedIds = computed(() => joinedList.value.map(j => j.competitionId))
const joinDialogVisible = ref(false)
const joinDialogComp = ref(null)
const joinGrade = ref('freshman')
const joining = ref(false)
const defaultGrade = ref('freshman')
const gradeOptions = [
  { key: 'freshman', label: '大一', desc: '打基础 · 入门赛' },
  { key: 'sophomore', label: '大二', desc: '专业核心竞赛' },
  { key: 'junior', label: '大三', desc: '进阶 · 冲奖项' },
  { key: 'senior', label: '大四', desc: '高阶 · 收官赛' }
]
const gradeLabelMap = { freshman: '大一', sophomore: '大二', junior: '大三', senior: '大四' }
const joinDialogTitle = computed(() => `加入「${joinDialogComp.value?.name || ''}」到成长规划`)
const isDialogCompJoined = computed(() => !!joinDialogComp.value && joinedIds.value.includes(compIdOf(joinDialogComp.value)))

// 专业对口过滤：默认只看对口，避免土木/护理/会计的学生一进来就看到满屏程序设计竞赛
const onlyMatch = ref(true)
const myMajorName = ref('')

const hasMajorInfo = computed(() => !!myMajorName.value)
// 「对口」只算精确对口的和面向全校的；仅同方向的比赛不算，否则统计学会看到地质技能竞赛
const isMyMatch = (c) => c.matchLevel === 'EXACT' || c.matchLevel === 'OPEN'
const matchedCount = computed(() => competitions.value.filter(isMyMatch).length)
const relatedCount = computed(() => competitions.value.filter(c => c.matchLevel === 'RELATED').length)
const openCount = computed(() => competitions.value.filter(c => c.registrationStatus === 'OPEN').length)

/** suitable_major 是 JSON 数组，['*'] 表示不限专业，这里不展示成「适合专业」 */
function majorList(comp) {
  if (!comp.suitableMajor) return []
  try {
    const arr = JSON.parse(comp.suitableMajor)
    return Array.isArray(arr) ? arr.filter(m => m !== '*') : []
  } catch (e) {
    return []
  }
}

const filteredComps = computed(() => competitions.value.filter(c => {
  if (onlyMatch.value && hasMajorInfo.value && !isMyMatch(c)) return false
  if (onlyOpen.value && c.registrationStatus !== 'OPEN') return false
  if (searchText.value && !c.name.includes(searchText.value)) return false
  if (filterType.value && c.type !== filterType.value) return false
  if (filterDiff.value && c.difficulty !== filterDiff.value) return false
  return true
}))

// 分页：每页 6 张卡片
const {
  currentPage: compCurrentPage, pageSize, total: compTotal, pageCount: compPageCount,
  paged: pagedComps, resetPage: resetCompPage
} = usePagination(filteredComps, 6)
// 任一筛选条件变化时回到第 1 页，避免停在第 3 页却只剩 1 条
watch([searchText, filterType, filterDiff, onlyMatch, onlyOpen], resetCompPage)

// 类型下拉从后端返回的竞赛数据里派生，保证任何类型都能被筛到（数据库里已有 20+ 种类型）
const typeOptions = computed(() => {
  const seen = []
  for (const c of competitions.value) {
    if (c.type && !seen.includes(c.type)) seen.push(c.type)
  }
  return seen
})

function diffTag(d) {
  if (d === 'BEGINNER') return 'success'; if (d === 'INTERMEDIATE') return 'warning'; return 'danger'
}
function diffLabel(d) {
  if (d === 'BEGINNER') return '入门'; if (d === 'INTERMEDIATE') return '进阶'; return '高级'
}
function scoreColor(s) {
  if (s >= 80) return '#66BB6A'; if (s >= 60) return 'var(--signal)'; return 'var(--amber)'
}
function getDaysLeft(comp) {
  if (!comp.registrationEnd) return 0
  return Math.ceil((new Date(comp.registrationEnd) - new Date()) / 86400000)
}
function countdownPercent(comp) {
  if (!comp.registrationStart || !comp.registrationEnd) return 100
  const total = new Date(comp.registrationEnd) - new Date(comp.registrationStart)
  const elapsed = Date.now() - new Date(comp.registrationStart)
  return Math.min(100, Math.max(0, Math.round(elapsed / total * 100)))
}
function openUrl(url) { if (url) window.open(url, '_blank') }
function compIdOf(comp) { return comp?.competitionId || comp?.id }
function gradeOf(id) {
  const hit = joinedList.value.find(j => j.competitionId === id)
  return hit ? (hit.gradeLabel || gradeLabelMap[hit.grade] || '') : ''
}
// 点「加入计划」先打开学年选择弹窗，不再直接本地打勾（之前点了不知道加到哪去了）
function handleJoin(comp) {
  joinDialogComp.value = comp
  const exist = joinedList.value.find(j => j.competitionId === compIdOf(comp))
  joinGrade.value = exist ? exist.grade : defaultGrade.value
  joinDialogVisible.value = true
}
async function confirmJoin() {
  const id = compIdOf(joinDialogComp.value)
  if (!id) return
  joining.value = true
  try {
    const res = await joinCompetitionPlanApi(id, joinGrade.value)
    joinedList.value = res.data || []
    joinDialogVisible.value = false
    ElMessage.success(res.message || '已加入成长规划')
  } catch (e) {} finally { joining.value = false }
}
async function handleRemoveJoined() {
  const id = compIdOf(joinDialogComp.value)
  if (!id) return
  joining.value = true
  try {
    const res = await removeCompetitionPlanApi(id)
    joinedList.value = res.data || []
    joinDialogVisible.value = false
    ElMessage.success('已从成长规划中移出')
  } catch (e) {} finally { joining.value = false }
}
async function loadJoined() {
  try { joinedList.value = (await getCompetitionPlanApi()).data || [] } catch (e) {}
}

async function fetchRecommendations() {
  loadingRec.value = true
  try {
    const res = await recommendCompetitionsApi()
    recommendations.value = res.data
  } catch (e) { if (!/档案|初始化/.test(e?.message || '')) ElMessage.error('推荐失败，请稍后重试') }
  finally { loadingRec.value = false }
}
async function switchToAI() {
  activeTab.value = 'ai'
  if (!recommendations.value.length) await fetchRecommendations()
}

onMounted(async () => {
  await Promise.all([loadMajorContext(), loadJoined()])
  try { competitions.value = (await getCompetitionsApi()).data }
  catch (e) { ElMessage.error('加载竞赛数据失败') }
})

/**
 * 取当前用户的专业名，用于「只看对口我的专业」。
 * 后端 /competitions 会自动按登录用户的档案专业标注 matchMyMajor，
 * 这里取专业名只是为了展示与高亮。未初始化档案时静默跳过。
 */
async function loadMajorContext() {
  try {
    const p = (await getProfileApi()).data
    if (p && p.majorName) myMajorName.value = p.majorName
    const gradeKey = { '大一': 'freshman', '大二': 'sophomore', '大三': 'junior', '大四': 'senior' }[p?.grade]
    if (gradeKey) defaultGrade.value = gradeKey
  } catch (e) {
    // 新用户还没建档，正常浏览全部竞赛
  }
}
</script>

<style scoped>
.comp-page { max-width: 1200px; margin: 0 auto; }
.page-hero { text-align: center; padding: 36px 0 20px; }
.page-hero h1 { font-size: 26px; font-weight: 700; display: flex; align-items: center; justify-content: center; gap: 10px; }
.page-hero p { color: var(--text-secondary); margin-top: 6px; font-size: 14px; }

/* 标签切换 */
.tab-bar { display: flex; justify-content: center; gap: 4px; margin-bottom: 28px; background: rgba(255,255,255,.04); border-radius: 12px; padding: 4px; width: fit-content; margin-left: auto; margin-right: auto; }
.tab-item {
  display: flex; align-items: center; gap: 6px; padding: 10px 22px; border-radius: 10px;
  cursor: pointer; font-size: 14px; font-weight: 500; color: var(--text-secondary); transition: all .2s;
}
.tab-item.active { background:var(--glass); color: var(--primary); box-shadow: var(--shadow-sm); }
.tab-item:hover:not(.active) { color: var(--text); }
.tab-badge {
  background: var(--primary); color:#fff; border-radius: 10px;
  padding: 1px 7px; font-size: 11px; font-weight: 600;
}

.filter-bar { display: flex; gap: 12px; margin-bottom: 14px; justify-content: center; align-items: center; flex-wrap: wrap; }
.search-input { width: 320px; }
/* el-select 在 flex 容器里会撑满一行，这里给固定宽度 */
.filter-bar :deep(.el-select) { width: 150px; }
@media (max-width: 560px) {
  .search-input { width: 100%; }
  .filter-bar :deep(.el-select) { width: calc(50% - 6px); }
}

/* 专业对口 */
.major-switch { display: flex; align-items: center; gap: 8px; padding: 0 4px; }
.major-switch-label { font-size: 13px; color: var(--text-secondary); white-space: nowrap; }
.major-tip {
  display: flex; align-items: center; justify-content: center; gap: 6px;
  font-size: 12.5px; color: var(--text-secondary); margin-bottom: 24px;
}
.major-tip strong { color: var(--primary); font-weight: 600; }
.major-tip .tip-note { color: var(--fog); }

.card-majors { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; margin-top: 12px; }
.majors-label { font-size: 11px; color: var(--fog); flex-shrink: 0; }
.major-chip {
  font-size: 11px; padding: 2px 8px; border-radius: 6px;
  background: rgba(255,255,255,.05); color: var(--text-secondary);
  border: 1px solid var(--border); white-space: nowrap;
}
.major-chip.mine { color: var(--primary); border-color: var(--primary); background: rgba(79,209,197,.08); }
.major-more { font-size: 11px; color: var(--fog); }

.comp-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(360px, 100%), 1fr)); gap: 22px; }
.comp-card { background:var(--glass); border-radius: var(--radius-lg); overflow: hidden; border: 1px solid var(--border); transition: all var(--transition); }
.comp-card:hover { transform: translateY(-3px); box-shadow: var(--shadow-lg); }
.card-accent { height: 4px; }
.card-accent.diff-BEGINNER { background: linear-gradient(90deg, #66BB6A, #55EFC4); }
.card-accent.diff-INTERMEDIATE { background: linear-gradient(90deg, var(--amber), #FF9F43); }
.card-accent.diff-ADVANCED { background: linear-gradient(90deg, #EF5350, #EE5A24); }
.card-body { padding: 20px 22px; }
.card-header-row { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; }
.card-type { font-size: 12px; color: var(--text-muted); }
.card-title { font-size: 16px; font-weight: 600; margin-bottom: 6px; line-height: 1.4; }
.card-desc { font-size: 12px; color: var(--text-muted); margin-bottom: 14px; line-height: 1.5; }
.card-dates { display: flex; gap: 24px; margin-bottom: 14px; }
.date-item { display: flex; align-items: flex-start; gap: 8px; font-size: 13px; }
.date-label { display: block; font-size: 11px; color: var(--text-muted); }
.date-val { display: block; color: var(--text-secondary); font-weight: 500; }
.countdown-bar { }
.countdown-text { font-size: 13px; margin-bottom: 4px; color: var(--text-secondary); }
.countdown-text strong { color: var(--primary); font-size: 16px; }
.countdown-text.expired { color: #EF5350; }
.card-footer { display: flex; flex-direction: column; align-items: stretch; gap: 2px; padding: 14px 22px; border-top: 1px solid var(--border); background: rgba(255,255,255,.02); }
.footer-row { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; min-width: 0; }
.footer-row .el-button { margin-left: 0; }
.reg-btn { flex-shrink: 0; }
.footer-hint { display: flex; align-items: flex-start; gap: 5px; margin-top: 8px; font-size: 11.5px; color: var(--text-muted); line-height: 1.5; word-break: break-word; min-width: 0; }
.footer-hint .el-icon { flex-shrink: 0; margin-top: 2px; }

/* 报名直达横幅 */
.reg-bar {
  display: flex; align-items: center; justify-content: space-between; gap: 14px; flex-wrap: wrap;
  padding: 14px 18px; margin-bottom: 18px; border-radius: var(--radius-lg);
  border: 1px solid rgba(79,209,197,.28); background: rgba(79,209,197,.06);
}
.reg-bar-main { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; min-width: 0; font-size: 13.5px; color: var(--text-secondary); }
.reg-bar-main strong { color: var(--primary); font-size: 17px; font-weight: 800; }
.reg-live-dot { width: 8px; height: 8px; border-radius: 50%; background: #4CD7A0; box-shadow: 0 0 0 4px rgba(76,215,160,.15); flex-shrink: 0; }
.reg-bar-sub { color: var(--text-muted); font-size: 12.5px; }
.reg-bar-switch { display: flex; align-items: center; gap: 8px; font-size: 13px; white-space: nowrap; }

/* 已加入规划横幅 */
.joined-bar {
  display: flex; align-items: center; gap: 10px; flex-wrap: wrap;
  padding: 12px 16px; margin-bottom: 16px; border-radius: var(--radius-lg);
  border: 1px solid rgba(245,165,36,.28); background: rgba(245,165,36,.06);
  font-size: 13px; color: var(--text-secondary);
}
.joined-bar .jb-text strong { color: #F5A524; font-size: 15px; }
.jb-chips { display: flex; align-items: center; gap: 6px; flex-wrap: wrap; flex: 1; min-width: 0; }
.jb-chip {
  font-size: 11.5px; padding: 2px 9px; border-radius: 999px; white-space: nowrap;
  color: #F5C97A; background: rgba(245,165,36,.10); border: 1px solid rgba(245,165,36,.22);
}
.jb-more { font-size: 11.5px; color: var(--text-muted); }
.joined-bar .el-button { flex-shrink: 0; }

/* 加入计划弹窗 */
.join-dialog .jd-comp { font-size: 15px; font-weight: 600; color: var(--text-primary); margin-bottom: 8px; line-height: 1.5; }
.join-dialog .jd-tip { font-size: 12.5px; color: var(--text-muted); line-height: 1.7; margin-bottom: 14px; }
.grade-picker { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.grade-opt {
  display: flex; flex-direction: column; align-items: center; gap: 3px; padding: 12px 8px;
  border-radius: 10px; border: 1px solid var(--border); background: var(--glass); cursor: pointer; transition: all .15s;
}
.grade-opt:hover { border-color: rgba(var(--signal-rgb),.4); }
.grade-opt.active { border-color: var(--signal); background: rgba(var(--signal-rgb),.12); }
.go-label { font-size: 15px; font-weight: 600; color: var(--text-primary); }
.grade-opt.active .go-label { color: var(--signal); }
.go-desc { font-size: 11px; color: var(--text-muted); }

/* AI推荐 */
.rec-loading { text-align: center; padding: 80px 0; }
.loading-icon { animation: spin 1.5s linear infinite; color: var(--primary); }
@keyframes spin { to { transform: rotate(360deg); } }
.rec-loading p { margin-top: 16px; color: var(--text-secondary); }

.rec-grid { display: flex; flex-direction: column; gap: 20px; }
.rec-card {
  display: flex; gap: 20px; background:var(--glass); border-radius: var(--radius-lg);
  border: 1px solid var(--border); padding: 24px; transition: all var(--transition);
}
.rec-card:hover { box-shadow: var(--shadow-lg); }
.rec-rank {
  width: 42px; height: 42px; border-radius: 12px;
  display: flex; align-items: center; justify-content: center;
  font-size: 18px; font-weight: 800; color: var(--white); flex-shrink: 0;
  background: linear-gradient(135deg, var(--primary), var(--primary-dark));
}
.rec-body { flex: 1; }
.rec-header { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 12px; }
.rec-header h3 { font-size: 18px; font-weight: 600; }

.rec-score-ring { position: relative; display: flex; align-items: center; justify-content: center; }
.score-ring { transition: stroke-dashoffset 1s ease; }
.score-num {
  position: absolute; font-size: 20px; font-weight: 800; color: var(--text);
}
.score-label { position: absolute; bottom: 16px; font-size: 10px; color: var(--text-muted); }

.rec-tags { display: flex; gap: 8px; margin-bottom: 14px; }
.rec-reasons { background: rgba(255,255,255,.025); border-radius: var(--radius-sm); padding: 14px 16px; margin-bottom: 14px; }
.reason-title { font-weight: 600; font-size: 13px; margin-bottom: 10px; }
.reason-item { display: flex; align-items: center; gap: 8px; font-size: 13px; color: var(--text-secondary); margin-bottom: 6px; }
.reason-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--primary); flex-shrink: 0; }
.rec-action { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; }
.rec-prep { font-size: 12px; color: var(--text-muted); margin-left: auto; line-height: 1.5; word-break: break-word; }
@media (max-width: 560px) {
  .reg-bar { flex-direction: column; align-items: flex-start; }
  .footer-row .el-button { flex-shrink: 0; }
}
</style>
