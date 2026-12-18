<template>
  <div class="plan-page">
    <div class="plan-hero">
      <h1>AI大学四年规划</h1>
      <p>基于你的专业、基础和兴趣，AI生成专属成长路线。每个阶段有明确目标、课程、技能和竞赛建议。</p>
      <el-button v-if="!plan" type="primary" size="large" @click="handleGenerate" :loading="generating">{{generating?'AI正在生成...':'生成我的四年规划'}}</el-button>
    </div>
    <div v-if="plan" class="plan-intro"><p>{{ plan.overview }}</p></div>
    <div v-if="plan" class="plan-tip">
      <el-icon><InfoFilled /></el-icon>
      <span>竞赛每年都会更新：点每个学年竞赛栏右侧的「AI 更新」可按最新竞赛库重新推荐，点「编辑」可手动增删；在竞赛中心点「加入计划」并选好大一 ~ 大四，竞赛会自动出现在对应学年。</span>
    </div>

    <div v-if="plan" class="years">
      <div class="yc" v-for="(year,key,idx) in years" :key="key" :class="{current:isCurrentYear(key)}">
        <div class="yc-top"><span class="yc-badge" :style="{background:colors[idx]}">{{idx+1}}</span><div class="yc-head"><h3>{{labels[key]}} · {{year.theme}}</h3><el-tag v-if="isCurrentYear(key)" size="small" effect="dark" round>当前阶段</el-tag></div></div>
        <div class="yc-body">
          <div class="yg" v-if="year.goals?.length"><span class="yl">目标</span><div class="yt"><span class="yt-t" v-for="g in year.goals" :key="g">{{g}}</span></div></div>
          <div class="yg" v-if="year.courses?.length"><span class="yl">课程</span><div class="yt"><span class="yt-t course" v-for="c in year.courses" :key="c">{{c}}</span></div></div>
          <div class="yg" v-if="year.skills?.length"><span class="yl">技能</span><div class="yt"><span class="yt-t skill" v-for="s in year.skills" :key="s">{{s}}</span></div></div>

          <!-- 竞赛：AI 建议可「AI 更新」或手动编辑；自己加入的竞赛单独标识，可移出 -->
          <div class="yg comp-row">
            <span class="yl">竞赛</span>
            <div class="yt">
              <span class="yt-t comp" v-for="c in aiCompsFor(key)" :key="'ai-' + c">{{c}}</span>
              <span class="yt-t joined" v-for="j in joinedByGrade[key] || []" :key="'j-' + j.competitionId">
                <span class="joined-flag">我加入的</span>{{ j.name }}
                <span class="joined-x" title="从成长规划移出" @click="removeJoined(j)">✕</span>
              </span>
              <span class="comp-empty" v-if="!aiCompsFor(key).length && !(joinedByGrade[key] || []).length">还没有竞赛建议，点「AI 更新」按你的专业推荐</span>
            </div>
            <div class="comp-ops">
              <el-button size="small" text type="primary" :loading="refreshingGrade === key" @click="refreshCompetitions(key)">AI 更新</el-button>
              <el-button size="small" text @click="openEdit(key)">编辑</el-button>
            </div>
          </div>

          <div v-if="year.tips" class="yc-tip">{{year.tips}}</div>
        </div>
      </div>
    </div>

    <div v-if="plan" class="plan-foot">
      <el-card v-if="plan.risks?.length" shadow="never"><template #header><span class="ct">风险提醒</span></template><div class="rks"><div class="rk" v-for="(r,i) in plan.risks" :key="i"><span class="rk-n">{{i+1}}</span><span>{{r}}</span></div></div></el-card>
      <el-card v-if="plan.certificates?.length" shadow="never"><template #header><span class="ct">推荐证书</span></template><div class="certs"><div class="ce" v-for="(c,i) in plan.certificates" :key="i"><span>{{['📜','🏅','📋','💼'][i]||'📌'}}</span> {{c}}</div></div></el-card>
    </div>

    <!-- 还没生成四年规划时，已加入的竞赛也要能看到，避免「点了加入不知道去哪了」 -->
    <div v-if="!plan && joinedList.length" class="joined-orphan">
      <h3>你已加入的竞赛（{{ joinedList.length }}）</h3>
      <p>生成 AI 四年规划后，它们会自动归档到对应学年；你在竞赛中心选的学年已经保存。</p>
      <div class="jo-list">
        <span class="yt-t joined" v-for="j in joinedList" :key="j.grade + '-' + j.competitionId">
          <span class="joined-flag">{{ j.gradeLabel || gradeLabelMap[j.grade] }}</span>{{ j.name }}
        </span>
      </div>
    </div>
    <el-empty v-if="!plan&&!generating" description="让AI为你生成专属大学四年规划" :image-size="80"/>

    <!-- 手动编辑某一学年的竞赛建议 -->
    <el-dialog v-model="editVisible" :title="editTitle" width="500px" append-to-body>
      <div class="edit-comps">
        <div class="ec-tags">
          <el-tag v-for="(name, idx) in editNames" :key="name + idx" closable @close="editNames.splice(idx, 1)">{{ name }}</el-tag>
          <span v-if="!editNames.length" class="ec-empty">这一学年还没有竞赛建议，在下面输入添加</span>
        </div>
        <div class="ec-add">
          <el-input v-model="newCompName" placeholder="输入竞赛名称，回车添加" maxlength="100" @keyup.enter="addEditName" />
          <el-button type="primary" plain @click="addEditName">添加</el-button>
        </div>
        <p class="ec-hint">最多 8 项。这里修改的是 AI 建议的竞赛；你自己从竞赛中心加入的竞赛会单独显示，不受影响。</p>
      </div>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingEdit" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { InfoFilled } from '@element-plus/icons-vue'
import { generatePlanApi, getPlanApi, refreshPlanCompetitionsApi, updatePlanCompetitionsApi } from '../api/plan'
import { getProfileApi } from '../api/profile'
import { getCompetitionPlanApi, removeCompetitionPlanApi } from '../api/competition'
import { ElMessage, ElMessageBox } from 'element-plus'

const plan = ref(null)
const generating = ref(false)
const labels = { freshman: '大一', sophomore: '大二', junior: '大三', senior: '大四' }
const colors = ['var(--signal)', '#66BB6A', '#EF5350', '#B8860B']
const currentGrade = ref('')
const joinedList = ref([])
const refreshingGrade = ref('')

const years = computed(() => {
  if (!plan.value) return {}
  const { overview, risks, certificates, joinedCompetitions, ...y } = plan.value
  return y
})
function isCurrentYear(k) { return labels[k] === currentGrade.value }

// 自己从竞赛中心加入的竞赛，按学年分组
const joinedByGrade = computed(() => {
  const grouped = { freshman: [], sophomore: [], junior: [], senior: [] }
  for (const j of joinedList.value) {
    if (!grouped[j.grade]) grouped[j.grade] = []
    grouped[j.grade].push(j)
  }
  return grouped
})
function joinedNames(key) {
  return (joinedByGrade.value[key] || []).map(j => j.name)
}
// AI 建议：去掉与「我加入的」重名的，避免同一场竞赛出现两次
function aiCompsFor(key) {
  const list = years.value[key]?.competitions || []
  const joined = joinedNames(key)
  return list.filter(name => !joined.includes(name))
}

async function loadPlan() {
  try { plan.value = (await getPlanApi()).data || null } catch (e) {}
}
async function loadJoined() {
  try { joinedList.value = (await getCompetitionPlanApi()).data || [] } catch (e) {}
}

onMounted(async () => {
  try { const profile = (await getProfileApi()).data; currentGrade.value = profile?.grade || '' } catch (e) {}
  await Promise.all([loadPlan(), loadJoined()])
})

async function handleGenerate() {
  generating.value = true
  try {
    await generatePlanApi()
    await loadPlan()
    ElMessage.success('AI四年规划生成完成')
  } catch (e) {
    if (!/档案|初始化/.test(e?.message || '')) ElMessage.error('生成失败，请稍后重试')
  } finally { generating.value = false }
}

/** 按最新竞赛库刷新某一学年的竞赛建议（AI 优先，无 Key 时按专业相关度兜底） */
async function refreshCompetitions(key) {
  refreshingGrade.value = key
  try {
    const res = await refreshPlanCompetitionsApi(key)
    plan.value = res.data || plan.value
    ElMessage.success(`${labels[key]}的竞赛建议已更新`)
  } catch (e) {} finally { refreshingGrade.value = '' }
}

// —— 手动编辑某一学年的竞赛建议 ——
const editVisible = ref(false)
const editGrade = ref('freshman')
const editNames = ref([])
const newCompName = ref('')
const savingEdit = ref(false)
const editTitle = computed(() => `编辑${labels[editGrade.value] || ''}的竞赛建议`)

function openEdit(key) {
  editGrade.value = key
  editNames.value = [...(years.value[key]?.competitions || [])]
  newCompName.value = ''
  editVisible.value = true
}
function addEditName() {
  const name = newCompName.value.trim()
  if (!name) return
  if (editNames.value.includes(name)) { ElMessage.info('这项竞赛已经在了'); return }
  if (editNames.value.length >= 8) { ElMessage.warning('每个学年最多保留 8 项竞赛'); return }
  editNames.value.push(name)
  newCompName.value = ''
}
async function saveEdit() {
  savingEdit.value = true
  try {
    const res = await updatePlanCompetitionsApi(editGrade.value, editNames.value)
    plan.value = res.data || plan.value
    editVisible.value = false
    ElMessage.success('竞赛列表已保存')
  } catch (e) {} finally { savingEdit.value = false }
}

/** 把学生自己加入的竞赛移出成长规划 */
async function removeJoined(item) {
  try {
    await ElMessageBox.confirm(`确定把「${item.name}」从${item.gradeLabel || gradeLabelMap[item.grade] || ''}的成长规划中移出吗？`, '移出竞赛', {
      type: 'warning', confirmButtonText: '移出', cancelButtonText: '取消'
    })
  } catch (e) { return }
  try {
    const res = await removeCompetitionPlanApi(item.competitionId)
    joinedList.value = res.data || []
    ElMessage.success('已移出成长规划')
  } catch (e) {}
}
const gradeLabelMap = { freshman: '大一', sophomore: '大二', junior: '大三', senior: '大四' }
</script>

<style scoped>
.plan-page{max-width:860px;margin:0 auto}
.plan-hero{text-align:center;padding:32px 0 16px}
.plan-hero h1{font-size:26px;font-weight:700;color:var(--ink);margin-bottom:6px}
.plan-hero p{color:var(--mist);font-size:14px;max-width:500px;margin:0 auto 16px;line-height:1.6}
.plan-intro{padding:14px 20px;border-radius:var(--radius);background:var(--navy-pale);border:1px solid rgba(var(--signal-rgb),.1);margin-bottom:14px;font-size:14px;color:var(--mist);line-height:1.7}
.plan-tip{display:flex;align-items:flex-start;gap:8px;padding:10px 14px;border-radius:var(--radius);border:1px solid rgba(var(--signal-rgb),.18);background:rgba(var(--signal-rgb),.05);color:var(--mist);font-size:12.5px;line-height:1.7;margin-bottom:20px}
.plan-tip .el-icon{flex-shrink:0;margin-top:3px;color:var(--signal)}
.years{display:flex;flex-direction:column;gap:12px;margin-bottom:24px}
.yc{background:var(--glass);border-radius:var(--radius-lg);border:1px solid var(--border);padding:20px 24px;transition:box-shadow var(--transition)}
.yc:hover{box-shadow:var(--shadow-sm)}
.yc.current{border-color:var(--signal);box-shadow:0 0 0 2px rgba(var(--signal-rgb),.06)}
.yc-top{display:flex;align-items:center;gap:12px;margin-bottom:14px}
.yc-badge{width:32px;height:32px;border-radius:9px;display:flex;align-items:center;justify-content:center;color:#fff;font-size:15px;font-weight:700;flex-shrink:0}
.yc-head{flex:1;display:flex;align-items:center;gap:8px}
.yc-head h3{font-size:16px;font-weight:600;color:var(--ink)}
.yc-body{display:flex;flex-direction:column;gap:10px}
.yg{display:flex;align-items:flex-start;gap:10px}
.yl{font-size:12px;font-weight:600;color:var(--mist);min-width:32px;padding-top:4px;flex-shrink:0}
.yt{display:flex;flex-wrap:wrap;gap:5px;flex:1;min-width:0}
.yt-t{padding:3px 10px;border-radius:20px;font-size:12.5px;background:var(--glass);color:var(--mist)}
.yt-t.course{background:var(--navy-pale);color:var(--signal)}
.yt-t.skill{background:var(--sage-pale);color:#66BB6A}
.yt-t.comp{background:var(--garnet-pale);color:#EF5350}
.yt-t.joined{display:inline-flex;align-items:center;gap:5px;background:rgba(245,165,36,.10);color:#F5C97A;border:1px solid rgba(245,165,36,.25)}
.joined-flag{font-size:10px;padding:0 5px;border-radius:999px;background:rgba(245,165,36,.18);color:#F5C97A}
.joined-x{cursor:pointer;font-size:11px;opacity:.65;margin-left:1px}
.joined-x:hover{opacity:1;color:#EF5350}
.comp-empty{font-size:12px;color:var(--text-muted);padding:3px 0}
.comp-ops{display:flex;align-items:center;flex-shrink:0}
.comp-ops :deep(.el-button){padding:4px 6px;height:auto;margin-left:0}
.comp-ops :deep(.el-button + .el-button){margin-left:4px}
.yc-tip{padding:8px 12px;border-radius:6px;background:rgba(245,165,36,.10);border-left:2px solid rgba(245,165,36,.45);font-size:12.5px;color:#F5C97A;line-height:1.6}
.plan-foot{display:grid;grid-template-columns:1fr 1fr;gap:16px;margin-bottom:28px}
.ct{font-size:14px;font-weight:600;color:var(--ink)}
.rks{display:flex;flex-direction:column;gap:8px}
.rk{display:flex;align-items:center;gap:8px;font-size:13.5px;color:var(--mist)}
.rk-n{width:20px;height:20px;border-radius:5px;font-size:11px;font-weight:700;background:var(--garnet-pale);color:#EF5350;display:flex;align-items:center;justify-content:center;flex-shrink:0}
.certs{display:grid;grid-template-columns:1fr 1fr;gap:7px}
.ce{display:flex;align-items:center;gap:6px;padding:9px 10px;border-radius:6px;font-size:13px;color:var(--mist);background:var(--glass)}

.joined-orphan{padding:16px 20px;border-radius:var(--radius-lg);border:1px solid rgba(245,165,36,.28);background:rgba(245,165,36,.05);margin-bottom:20px}
.joined-orphan h3{font-size:15px;margin-bottom:4px;color:var(--ink)}
.joined-orphan p{font-size:12.5px;color:var(--text-muted);margin-bottom:10px;line-height:1.6}
.jo-list{display:flex;flex-wrap:wrap;gap:6px}

.edit-comps .ec-tags{display:flex;flex-wrap:wrap;gap:6px;min-height:32px;margin-bottom:12px}
.ec-empty{font-size:12.5px;color:var(--text-muted)}
.ec-add{display:flex;gap:8px}
.ec-add .el-input{flex:1}
.ec-hint{margin-top:10px;font-size:12px;color:var(--text-muted);line-height:1.6}

@media (max-width:820px){
  .plan-hero h1{font-size:22px}
  .plan-foot{grid-template-columns:1fr}
  .certs{grid-template-columns:1fr}
  .yc{padding:16px 16px}
  .yc-head h3{font-size:14.5px}
  .comp-row{flex-wrap:wrap}
  .comp-ops{margin-left:42px}
}
</style>
