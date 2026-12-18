<template>
  <div class="bili-page">
    <div class="page-hero">
      <h1><el-icon><VideoPlay /></el-icon> B站课堂 · 公开课推荐</h1>
      <p>{{ majorName ? `${majorName} · 为你精选的 B 站公开课` : '为你的专业精选的 B 站公开课' }}</p>
    </div>

    <!-- 标签切换：与竞赛中心一致的「全部 / AI智能推荐」分段控件 -->
    <div class="tab-bar">
      <div class="tab-item" :class="{ active: activeTab === 'all' }" @click="activeTab = 'all'">
        <el-icon><List /></el-icon> 全部课程
      </div>
      <div class="tab-item" :class="{ active: activeTab === 'ai' }" @click="switchToAI">
        <el-icon><MagicStick /></el-icon> AI智能推荐
        <span class="tab-badge" v-if="recommendations.length">{{ recommendations.length }}</span>
      </div>
    </div>

    <!-- 为你推荐 -->
    <div v-if="activeTab === 'ai'" class="section">
      <div class="section-head">
        <h2><span class="spark">✦</span> 按你的专业推荐</h2>
        <span class="section-sub" v-if="majorName">
          「{{ majorName }}」在资源库中有 {{ exactTotal }} 门直接对口课程 · 本页优先展示 {{ exactPicked }} 门专业对口课，
          相近专业最多 3 门、通用技能最多 2 门，不对口的一律不推
        </span>
        <span class="section-sub" v-else>先在个人档案里选择专业，即可获得按专业精确匹配的课程推荐</span>
      </div>
      <div class="card-grid" v-if="recommendations.length">
        <div class="bili-card rec" v-for="r in pagedRecommendations" :key="'rec-' + r.id">
          <div class="card-top">
            <el-tag size="small" effect="dark" class="cat-tag">{{ r.category }}</el-tag>
            <el-tag :type="diffTag(r.difficulty)" size="small" effect="plain">{{ diffLabel(r.difficulty) }}</el-tag>
          </div>
          <h4 class="card-title">{{ r.title }}</h4>
          <p class="card-desc">{{ r.description }}</p>
          <div class="match-line">
            <span class="match-label" :class="scoreClass(r.score)">{{ r.matchLabel || labelOf(r.score) }}</span>
            <span class="match-score">{{ r.score }}分</span>
            <span class="match-reason">{{ r.matchReason }}</span>
          </div>
          <div class="card-footer">
            <span class="up-name"><el-icon><UserFilled /></el-icon> {{ r.uploader }}</span>
            <a :href="r.url" target="_blank" rel="noopener" class="go-btn">去B站学习 ↗</a>
          </div>
        </div>
      </div>
      <!-- 推荐区分页：每页 6 张 -->
      <div class="page-bar" v-if="recTotal > 6">
        <span class="page-info">共 {{ recTotal }} 门推荐 · 第 {{ recCurrentPage }} / {{ recPageCount }} 页</span>
        <el-pagination v-model:current-page="recCurrentPage" :page-size="6" :total="recTotal"
          layout="prev, pager, next" background size="default" />
      </div>
      <div class="empty-tip" v-if="!recommendations.length">
        <el-icon><MagicStick /></el-icon>
        <span v-if="majorName">暂无与你专业匹配的推荐课程，可以切到「全部课程」自由搜索</span>
        <span v-else>先在个人档案里选择专业，就能获得按专业精确匹配的课程推荐</span>
      </div>
    </div>

    <!-- 全部资源 -->
    <div v-else class="section">
      <div class="section-head">
        <h2>全部公开课资源库</h2>
        <span class="section-sub">共 {{ totalCount }} 门 · 覆盖全部 175 个专业 · 链接直达 B 站搜索，课程名+UP主精准命中</span>
      </div>

      <div class="filter-bar">
        <div class="cat-chips">
          <button class="chip" :class="{ active: activeCategory === '' }" @click="filterCategory('')">全部</button>
          <button class="chip" v-for="(count, cat) in categories" :key="cat"
            :class="{ active: activeCategory === cat }" @click="filterCategory(cat)">
            {{ cat }} <span class="chip-count">{{ count }}</span>
          </button>
        </div>
        <el-input v-model="searchKeyword" placeholder="搜课程 / UP主 / 关键词，如 Python、高数" clearable
          class="search-input" @keyup.enter="loadResources" @clear="loadResources">
          <template #append>
            <el-button @click="loadResources"><el-icon><Search /></el-icon></el-button>
          </template>
        </el-input>
      </div>

      <div class="card-grid" v-if="resources.length">
        <div class="bili-card" v-for="r in pagedResources" :key="r.id">
          <div class="card-top">
            <el-tag size="small" effect="plain" class="cat-tag">{{ r.category }}</el-tag>
            <el-tag :type="diffTag(r.difficulty)" size="small" effect="plain">{{ diffLabel(r.difficulty) }}</el-tag>
          </div>
          <h4 class="card-title">{{ r.title }}</h4>
          <p class="card-desc">{{ r.description }}</p>
          <div class="card-footer">
            <span class="up-name"><el-icon><UserFilled /></el-icon> {{ r.uploader }}</span>
            <a :href="r.url" target="_blank" rel="noopener" class="go-btn">去B站学习 ↗</a>
          </div>
        </div>
      </div>
      <!-- 分页：每页 6 张资源卡片 -->
      <div class="page-bar" v-if="biliTotal > pageSize">
        <span class="page-info">共 {{ biliTotal }} 个学习资源 · 第 {{ biliCurrentPage }} / {{ biliPageCount }} 页</span>
        <el-pagination v-model:current-page="biliCurrentPage" :page-size="pageSize" :total="biliTotal"
          layout="prev, pager, next" background size="default" />
      </div>
      <div class="empty-tip" v-if="!resources.length">
        <el-icon><Search /></el-icon>
        <span>没有匹配「{{ searchKeyword }}」的资源，换个关键词试试（也可以在 AI 助手里直接问）</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { usePagination } from '../composables/usePagination'
import { VideoPlay, Search, UserFilled, List, MagicStick } from '@element-plus/icons-vue'
import { getBilibiliCategoriesApi, getBilibiliResourcesApi, getBilibiliRecommendApi } from '../api/bilibili'

const activeTab = ref('all')
function switchToAI() { activeTab.value = 'ai' }

const recommendations = ref([])
const resources = ref([])
const categories = ref({})
const totalCount = ref(0)
const majorName = ref('')
const exactTotal = ref(0)
const exactPicked = ref(0)
const activeCategory = ref('')
const searchKeyword = ref('')

// 分页：推荐区与资源库都每页 6 张；源列表变化后回到第 1 页
const {
  currentPage: recCurrentPage, total: recTotal, pageCount: recPageCount,
  paged: pagedRecommendations, resetPage: resetRecPage
} = usePagination(recommendations, 6)
watch(recommendations, resetRecPage)

const {
  currentPage: biliCurrentPage, pageSize, total: biliTotal, pageCount: biliPageCount,
  paged: pagedResources, resetPage: resetBiliPage
} = usePagination(resources, 6)
watch(resources, resetBiliPage)

function diffTag(d) {
  if (d === 'BEGINNER') return 'success'
  if (d === 'INTERMEDIATE') return 'warning'
  return 'danger'
}
function diffLabel(d) {
  if (d === 'BEGINNER') return '入门'
  if (d === 'INTERMEDIATE') return '进阶'
  return '高级'
}
function scoreClass(s) {
  if (s >= 100) return 'exact'
  if (s >= 80) return 'related'
  return 'open'
}
function labelOf(s) {
  if (s >= 100) return '专业对口'
  if (s >= 80) return '相近专业'
  return '通用技能'
}

function filterCategory(cat) {
  activeCategory.value = cat
  loadResources()
}

async function loadResources() {
  try {
    const params = {}
    if (activeCategory.value) params.category = activeCategory.value
    if (searchKeyword.value.trim()) params.keyword = searchKeyword.value.trim()
    const res = await getBilibiliResourcesApi(params)
    resources.value = res.data || []
  } catch (e) {
    resources.value = []
  }
}

onMounted(async () => {
  try {
    const cat = await getBilibiliCategoriesApi()
    categories.value = cat.data?.categories || {}
    totalCount.value = cat.data?.total || 0
  } catch (e) { /* 忽略，筛选条降级为空 */ }

  try {
    const rec = await getBilibiliRecommendApi()
    recommendations.value = rec.data?.recommendations || []
    majorName.value = rec.data?.majorName || ''
    exactTotal.value = rec.data?.exactTotal || 0
    exactPicked.value = rec.data?.exactPicked || 0
  } catch (e) { /* 未初始化档案时推荐区不显示 */ }

  loadResources()
})
</script>

<style scoped>
.bili-page { max-width: 1100px; margin: 0 auto; }
.page-hero { text-align: center; padding: 36px 0 20px; }
.page-hero h1 { font-size: 26px; font-weight: 700; display: flex; align-items: center; justify-content: center; gap: 10px; }
.page-hero p { color: var(--text-secondary); margin-top: 6px; font-size: 14px; }

/* 标签切换：与竞赛中心完全一致的分段控件（居中、配色、尺寸一致） */
.tab-bar { display: flex; justify-content: center; gap: 4px; margin-bottom: 28px; background: rgba(255,255,255,.04); border-radius: 12px; padding: 4px; width: fit-content; margin-left: auto; margin-right: auto; }
.tab-item {
  display: flex; align-items: center; gap: 6px; padding: 10px 22px; border-radius: 10px;
  cursor: pointer; font-size: 14px; font-weight: 500; color: var(--text-secondary); transition: all .2s;
}
.tab-item.active { background: var(--glass); color: var(--primary); box-shadow: var(--shadow-sm); }
.tab-item:hover:not(.active) { color: var(--text); }
.tab-badge {
  background: var(--primary); color: #fff; border-radius: 10px;
  padding: 1px 7px; font-size: 11px; font-weight: 600;
}

.section { margin-bottom: 40px; }
.section-head { display: flex; align-items: baseline; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
.section-head h2 { font-size: 18px; font-weight: 700; }
.spark { color: var(--signal); margin-right: 2px; }
.section-sub { font-size: 12px; color: var(--text-muted); }

.card-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 16px; }

.bili-card {
  background: var(--glass); border: 1.5px solid var(--border); border-radius: var(--radius);
  padding: 18px 20px; display: flex; flex-direction: column; gap: 10px;
  transition: all var(--transition);
}
.bili-card:hover { transform: translateY(-3px); box-shadow: var(--shadow-lg); border-color: rgba(255,181,107,.4); }
.bili-card.rec { border-color: rgba(255,181,107,.3); }

.card-top { display: flex; justify-content: space-between; align-items: center; gap: 8px; }
.cat-tag { background: rgba(255,181,107,.12); color: #FFB56B; border-color: transparent; flex-shrink: 0; }
.card-title { font-size: 15px; font-weight: 600; line-height: 1.4; word-break: break-word; }
.card-desc { font-size: 12px; color: var(--text-muted); line-height: 1.6; flex: 1; word-break: break-word; }

.match-line { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.match-label { font-size: 11px; font-weight: 700; padding: 2px 8px; border-radius: 10px; flex-shrink: 0; white-space: nowrap; }
.match-label.exact { color: #4CD7A0; background: rgba(0,210,160,.12); }
.match-label.related { color: #FFB56B; background: rgba(255,181,107,.12); }
.match-label.open { color: var(--text-muted); background: rgba(255,255,255,.06); }
.match-score { font-size: 11px; color: var(--text-muted); flex-shrink: 0; white-space: nowrap; }
.match-reason { font-size: 11.5px; color: var(--text-secondary); word-break: break-word; min-width: 0; }

.card-footer { display: flex; justify-content: space-between; align-items: center; margin-top: 4px; gap: 10px; }
.up-name { font-size: 12px; color: var(--text-muted); display: flex; align-items: center; gap: 4px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; min-width: 0; }
.go-btn {
  font-size: 12.5px; font-weight: 600; color: #FF9F69; text-decoration: none;
  padding: 5px 12px; border-radius: 6px; background: rgba(255,159,105,.12);
  transition: all var(--transition); flex-shrink: 0; white-space: nowrap;
}
.go-btn:hover { background: rgba(255,159,105,.22); }

.filter-bar { display: flex; gap: 16px; margin-bottom: 20px; flex-wrap: wrap; align-items: center; }
.cat-chips { display: flex; gap: 6px; flex-wrap: wrap; flex: 1; }
.chip {
  font-size: 12px; padding: 5px 12px; border-radius: 14px; cursor: pointer;
  background: transparent; color: var(--text-secondary);
  border: 1px solid var(--border); transition: all var(--transition);
}
.chip:hover { color: var(--text); border-color: var(--text-muted); }
.chip.active { color: #FF9F69; border-color: rgba(255,159,105,.5); background: rgba(255,159,105,.1); font-weight: 600; }
.chip-count { opacity: .6; font-size: 11px; }
.search-input { width: 280px; }

.empty-tip {
  display: flex; align-items: center; justify-content: center; gap: 8px;
  padding: 40px; color: var(--text-muted); font-size: 13px;
  border: 1px dashed var(--border); border-radius: var(--radius);
}
</style>
