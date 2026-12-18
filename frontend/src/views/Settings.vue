<template>
  <div class="settings-page">
    <div class="page-hero">
      <h1>API 设置</h1>
      <p>全站 AI 能力共用的大模型接口，按账号隔离；不填则使用系统默认 Key 或本地规则编排模式</p>
    </div>

    <el-card shadow="never" class="settings-card">
      <div class="scope-guide">
        <div class="sg-head">
          <span class="sg-ico">🧭</span>
          <div>
            <b>这个设置的作用与影响范围</b>
            <p>这里配置的是<b>全站 AI 能力共用</b>的大模型接口，<b>不只对 AI 助手生效</b>——凡是"智能生成 / 智能分析"的功能都走它。</p>
          </div>
        </div>
        <div class="sg-section-title">✅ 会使用这个 Key 的功能</div>
        <div class="sg-chips">
          <span class="sg-chip">AI 助手对话</span>
          <span class="sg-chip">AI 成长规划（四年规划）</span>
          <span class="sg-chip">学习计划生成</span>
          <span class="sg-chip">竞赛智能推荐</span>
          <span class="sg-chip">AI 简历生成</span>
          <span class="sg-chip">学生 AI 画像</span>
          <span class="sg-chip">证书 / 成绩单图片识别</span>
        </div>
        <div class="sg-section-title mute">⛔ 不依赖这个 Key 的功能</div>
        <div class="sg-chips mute-chips">
          <span class="sg-chip">专业课程</span>
          <span class="sg-chip">B站课堂</span>
          <span class="sg-chip">学习打卡记录</span>
          <span class="sg-chip">账号与资料管理</span>
        </div>
        <p class="sg-foot">上排数据功能不调用大模型，无论是否配置 Key 都能正常使用。演示账号已预先配好 Key 可直接体验；自己注册的新账号需在此填写自己的 Key，或直接使用系统默认额度。</p>
      </div>

      <div class="key-guide">
        <div class="kg-title"><span class="kg-ico">🔑</span>每个账号用自己的 Key，按账号隔离</div>
        <ul>
          <li><b>归属隔离</b>：Key 只保存在你自己的账号下，读取接口只返回打码形式（如 <code>sk-1****abcd</code>），其他用户和管理员都看不到明文。</li>
          <li><b>生效顺序</b>：个人 Key ＞ 系统默认 Key ＞ 本地规则编排模式；未配置时功能照常可用，页面会明确标注不是大模型输出。</li>
          <li><b>公共 / 演示账号</b>：建议填写小额专用 Key，并在服务商控制台设置消费限额，避免额度被他人消耗。</li>
        </ul>
      </div>

      <div class="provider-tabs">
        <div class="p-tab" :class="{active:provider==='deepseek'}" @click="switchProvider('deepseek')">
          <span class="pt-icon">🔮</span>
          <div><b>DeepSeek</b><small>deepseek-chat</small></div>
        </div>
        <div class="p-tab" :class="{active:provider==='openai'}" @click="switchProvider('openai')">
          <span class="pt-icon">🤖</span>
          <div><b>OpenAI</b><small>gpt-4o / gpt-3.5</small></div>
        </div>
        <div class="p-tab" :class="{active:provider==='qwen'}" @click="switchProvider('qwen')">
          <span class="pt-icon">☁️</span>
          <div><b>通义千问</b><small>qwen-turbo / plus</small></div>
        </div>
        <div class="p-tab" :class="{active:provider==='custom'}" @click="switchProvider('custom')">
          <span class="pt-icon">⚙️</span>
          <div><b>自定义</b><small>兼容OpenAI格式</small></div>
        </div>
      </div>

      <el-form label-width="100px" class="settings-form">
        <el-form-item label="API Key">
          <el-input v-model="form.apiKey" type="password" show-password
            :placeholder="savedKeyMask ? `已保存 ${savedKeyMask}，留空表示不修改` : 'sk-xxxxxxxxxxxxxxxx'" size="large" />
          <div class="form-tip">你的 Key 仅保存在你自己的账号下；已保存时只回显打码形式，留空保存不会覆盖原 Key</div>
        </el-form-item>
        <el-form-item label="API 地址">
          <el-input v-model="form.apiUrl" size="large" />
        </el-form-item>
        <el-form-item label="模型名称">
          <el-input v-model="form.model" size="large" />
        </el-form-item>
      </el-form>

      <div class="settings-actions">
        <el-button size="large" @click="handleTest" :loading="testing">
          <el-icon><Connection /></el-icon> 测试连接
        </el-button>
        <el-button type="primary" size="large" @click="handleSave" :loading="saving">
          保存设置
        </el-button>
      </div>

      <div v-if="testResult" class="test-result" :class="testResult.status">
        <el-icon :size="20"><component :is="testResult.status==='ok'?'SuccessFilled':'WarningFilled'" /></el-icon>
        <span>{{ testResult.message }}</span>
      </div>

      <div class="status-badge" :class="statusClass">
        <span class="sb-dot"></span>
        {{ statusText }}
      </div>
    </el-card>

    <div class="info-card">
      <h3>如何获取 API Key？</h3>
      <div class="info-steps">
        <div class="info-step">
          <span class="is-num">1</span>
          <div>
            <b>DeepSeek</b>
            <p>访问 <a href="https://platform.deepseek.com" target="_blank">platform.deepseek.com</a> 注册，在「API Keys」页面创建。新用户通常有免费额度。</p>
          </div>
        </div>
        <div class="info-step">
          <span class="is-num">2</span>
          <div>
            <b>通义千问</b>
            <p>访问 <a href="https://dashscope.console.aliyun.com" target="_blank">阿里云灵积</a>，开通模型服务获取 Key。</p>
          </div>
        </div>
        <div class="info-step">
          <span class="is-num">3</span>
          <div>
            <b>配置到智途</b>
            <p>将 Key 粘贴到上方输入框，点击测试连接，通过后保存即可。</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { Connection, SuccessFilled, WarningFilled } from '@element-plus/icons-vue'
import { getSettingsApi, saveSettingsApi, testConnectionApi } from '../api/settings'
import { getAiStatusApi } from '../api/ai'
import { ElMessage } from 'element-plus'

const provider = ref('deepseek')
const hasKey = ref(false)
const savedKeyMask = ref('')
const saving = ref(false)
const testing = ref(false)
const testResult = ref(null)
const aiStatus = reactive({ configured: false, model: '', keySource: 'NONE' })

const statusText = computed(() => {
  if (aiStatus.keySource === 'USER') {
    return `当前生效：个人 API Key${aiStatus.model ? '（' + aiStatus.model + '）' : ''} · 优先级最高`
  }
  if (aiStatus.keySource === 'SYSTEM') {
    return `当前生效：系统默认 Key${aiStatus.model ? '（' + aiStatus.model + '）' : ''} · 建议填写你自己的 Key，使用个人额度`
  }
  return '当前未配置 Key · 规则编排模式（工具调用与 RAG 溯源正常，页面会明确标注非大模型输出）'
})
const statusClass = computed(() => ({
  active: aiStatus.keySource === 'USER',
  system: aiStatus.keySource === 'SYSTEM'
}))

const form = reactive({ apiKey: '', apiUrl: 'https://api.deepseek.com/v1', model: 'deepseek-chat' })

const providers = {
  deepseek: { url: 'https://api.deepseek.com/v1', model: 'deepseek-chat' },
  openai: { url: 'https://api.openai.com/v1', model: 'gpt-4o' },
  qwen: { url: 'https://dashscope.aliyuncs.com/compatible-mode/v1', model: 'qwen-plus' },
  custom: { url: '', model: '' },
}

function switchProvider(key) {
  provider.value = key
  form.apiUrl = providers[key].url
  form.model = providers[key].model
}

async function refreshSettings(clearKeyInput = false) {
  try {
    const d = (await getSettingsApi()).data || {}
    hasKey.value = !!d.hasKey
    // 接口只返回打码后的 Key；不能把打码值回填进输入框，否则再次保存会把
    // 真实 Key 覆盖成「sk-1****abcd」这种字符串。已保存状态只用作 placeholder。
    savedKeyMask.value = d.hasKey ? (d.apiKey || '') : ''
    if (d.apiUrl) form.apiUrl = d.apiUrl
    if (d.model) form.model = d.model
    if (clearKeyInput) form.apiKey = ''
  } catch (e) {}
}

async function loadStatus() {
  try {
    Object.assign(aiStatus, (await getAiStatusApi()).data || {})
  } catch (e) {}
}

onMounted(async () => {
  await refreshSettings()
  await loadStatus()
})

async function handleSave() {
  saving.value = true
  try {
    const payload = { apiUrl: form.apiUrl, model: form.model }
    if (form.apiKey) payload.apiKey = form.apiKey
    await saveSettingsApi(payload)
    ElMessage.success('设置已保存')
    await refreshSettings(true)
    await loadStatus()
  } catch (e) {} finally { saving.value = false }
}

async function handleTest() {
  if (!form.apiKey && !savedKeyMask.value) { ElMessage.warning('请先填写 API Key'); return }
  testing.value = true; testResult.value = null
  try {
    const payload = { apiUrl: form.apiUrl, model: form.model }
    if (form.apiKey) payload.apiKey = form.apiKey
    await saveSettingsApi(payload)
    await refreshSettings(true)
    const res = await testConnectionApi()
    testResult.value = res.data
    await loadStatus()
  } catch (e) {} finally { testing.value = false }
}
</script>

<style scoped>
.settings-page { max-width: 680px; margin: 0 auto; }
.page-hero { text-align: center; padding: 36px 0 20px; }
.page-hero h1 { font-size: 26px; font-weight: 700; color: var(--slate-900); }
.page-hero p { color: var(--slate-500); margin-top: 6px; font-size: 14px; }

.settings-card { border-radius: var(--radius-lg); margin-bottom: 24px; }

.scope-guide {
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  padding: 14px 16px;
  margin-bottom: 18px;
  background: var(--glass);
}
.sg-head { display: flex; gap: 9px; align-items: flex-start; }
.sg-ico { font-size: 16px; line-height: 1.5; }
.sg-head b { font-size: 13.5px; color: var(--slate-900); }
.sg-head p { font-size: 12.5px; line-height: 1.6; color: var(--slate-500); margin: 5px 0 0; }
.sg-head p b { color: var(--signal); font-weight: 600; }
.sg-section-title { font-size: 12px; font-weight: 600; color: var(--slate-600, var(--slate-500)); margin: 14px 0 8px; }
.sg-section-title.mute { color: var(--slate-400); }
.sg-chips { display: flex; flex-wrap: wrap; gap: 7px; }
.sg-chip {
  font-size: 12px; padding: 5px 10px; border-radius: 999px;
  background: var(--ocean-pale); border: 1px solid rgba(64,158,255,.2); color: var(--signal);
}
.mute-chips .sg-chip { background: rgba(127,140,141,.1); border-color: var(--border); color: var(--slate-500); }
.sg-foot {
  font-size: 12px; line-height: 1.65; color: var(--slate-500);
  margin: 14px 0 0; padding-top: 12px; border-top: 1px dashed var(--border);
}

.key-guide {
  background: var(--ocean-pale); border: 1px solid rgba(64,158,255,.18);
  border-radius: var(--radius-sm); padding: 14px 16px; margin-bottom: 22px;
}
.kg-title { display: flex; align-items: center; gap: 8px; font-size: 13.5px; font-weight: 600; color: var(--slate-900); margin-bottom: 8px; }
.kg-ico { font-size: 15px; }
.key-guide ul { margin: 0; padding-left: 18px; display: flex; flex-direction: column; gap: 6px; }
.key-guide li { font-size: 12.5px; line-height: 1.65; color: var(--slate-600, var(--slate-500)); }
.key-guide li b { color: var(--slate-900); font-weight: 600; }
.key-guide code { font-size: 12px; padding: 1px 5px; border-radius: 4px; background: rgba(0,0,0,.05); }

.provider-tabs { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 28px; }
.p-tab {
  padding: 12px 10px; border-radius: var(--radius-sm);
  border: 2px solid var(--border); cursor: pointer;
  display: flex; align-items: center; gap: 10px; transition: all .2s;
}
.p-tab:hover { border-color: var(--ocean-light); }
.p-tab.active { border-color: var(--signal); background: var(--ocean-pale); }
.pt-icon { font-size: 24px; }
.p-tab b { display: block; font-size: 13px; color: var(--slate-900); }
.p-tab small { display: block; font-size: 11px; color: var(--slate-400); }

.form-tip { font-size: 12px; color: var(--slate-400); margin-top: 4px; }
.settings-actions { display: flex; gap: 12px; justify-content: center; margin-bottom: 16px; }
.test-result {
  display: flex; align-items: center; gap: 8px;
  padding: 12px 16px; border-radius: 8px; margin-bottom: 16px; font-size: 14px;
}
.test-result.ok { background: var(--teal-pale); color: #66BB6A; }
.test-result.error { background: var(--rose-pale); color: #EF5350; }

.status-badge {
  display: flex; align-items: center; gap: 8px;
  padding: 12px 16px; border-radius: 8px; font-size: 13px;
  background: var(--amber-pale); color: #F5C97A;
}
.status-badge.active { background: var(--teal-pale); color: #66BB6A; }
.status-badge.system { background: var(--ocean-pale); color: var(--signal); }
.sb-dot { width: 8px; height: 8px; border-radius: 50%; background: #F5A524; }
.status-badge.active .sb-dot { background: #66BB6A; }
.status-badge.system .sb-dot { background: var(--signal); }

.info-card { background:var(--glass); border-radius: var(--radius-lg); border: 1px solid var(--border); padding: 24px; }
.info-card h3 { font-size: 16px; color: var(--slate-900); margin-bottom: 16px; }
.info-steps { display: flex; flex-direction: column; gap: 14px; }
.info-step { display: flex; gap: 12px; font-size: 14px; }
.is-num {
  width: 28px; height: 28px; border-radius: 8px;
  background: var(--ocean-pale); color: var(--signal);
  display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 13px; flex-shrink: 0;
}
.info-step b { display: block; margin-bottom: 2px; color: var(--slate-900); }
.info-step p { color: var(--slate-500); font-size: 13px; line-height: 1.6; }
.info-step a { color: var(--signal); }

@media (max-width:820px) {
  .provider-tabs { grid-template-columns: repeat(2, 1fr); }
  .page-hero h1 { font-size: 22px; }
  .settings-actions { flex-direction: column; }
  .settings-actions .el-button { width: 100%; }
}
</style>
