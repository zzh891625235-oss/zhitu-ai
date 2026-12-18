<template>
  <footer class="app-footer">
    <div class="footer-inner">
      <div class="footer-grid">
        <!-- 品牌 + 一句话定位 -->
        <div class="footer-col footer-brand">
          <div class="fb-logo"><span class="fb-dot"></span>ZHITU<span class="fb-cn">智途</span></div>
          <p class="fb-desc">面向大学生的 AI 成长规划平台——从专业学习、竞赛规划到简历与 AI 助手，把每一步成长都落到可追溯的数据上。</p>
        </div>

        <!-- 功能导航 -->
        <div class="footer-col">
          <h4>功能导航</h4>
          <router-link to="/home/plan">AI 成长规划</router-link>
          <router-link to="/home/courses">专业学习</router-link>
          <router-link to="/home/bilibili">B 站课堂</router-link>
          <router-link to="/home/competitions">竞赛中心</router-link>
          <router-link to="/home/assistant">AI 助手</router-link>
        </div>

        <!-- 成长工具 -->
        <div class="footer-col">
          <h4>成长工具</h4>
          <router-link to="/home/growth">成长档案</router-link>
          <router-link to="/home/resume">AI 简历</router-link>
          <router-link to="/home/career">发展方向</router-link>
          <router-link to="/home/settings">API 设置</router-link>
        </div>

        <!-- 关于 / 说明 -->
        <div class="footer-col">
          <h4>关于智途</h4>
          <span class="ft-note">资源以搜索直达，避免视频失效</span>
          <span class="ft-note">AI 建议均可追溯至真实数据</span>
          <span class="ft-note">个人 Key 按账号隔离保存</span>
        </div>
      </div>

      <!-- 通用提示：原 B 站课堂页内的说明，提升到全站页脚统一展示 -->
      <div class="footer-tip">
        <el-icon><InfoFilled /></el-icon>
        <span>课程资源采用「课程名 + UP 主」搜索直达，避免视频下架导致 BV 号失效；你也可以在 <router-link to="/home/assistant">AI 助手</router-link> 里直接问「高数去哪学」，AI 会检索资源库并给出可追溯的链接。</span>
      </div>

      <div class="footer-bottom">
        <span>© {{ year }} 智途 AI · ZHITU</span>
        <span class="fb-sep">·</span>
        <span>用数据规划成长，让每一步都有迹可循</span>
      </div>
    </div>
  </footer>
</template>

<script setup>
import { computed } from 'vue'
import { InfoFilled } from '@element-plus/icons-vue'

const year = computed(() => new Date().getFullYear())
</script>

<style scoped>
.app-footer {
  position: relative;
  z-index: 1;
  margin-top: 40px;
  border-top: 1px solid var(--border);
  background: var(--glass);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
}
.footer-inner { max-width: 1200px; margin: 0 auto; padding: 32px 28px 20px; }

.footer-grid {
  display: grid;
  grid-template-columns: 2.2fr 1fr 1fr 1.3fr;
  gap: 32px;
}
.footer-col { display: flex; flex-direction: column; gap: 9px; }
.footer-col h4 {
  font-size: 12.5px; font-weight: 600; color: var(--slate-900);
  margin: 2px 0 3px; letter-spacing: .02em;
}
.footer-col a, .ft-note {
  font-size: 12px; color: var(--slate-500); text-decoration: none;
  line-height: 1.5; transition: color var(--transition-fast);
}
.footer-col a:hover { color: var(--signal); }
.ft-note { cursor: default; }

.fb-logo {
  display: flex; align-items: center; gap: 8px;
  font-size: 14px; font-weight: 600; letter-spacing: .12em; color: var(--slate-900);
}
.fb-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--signal); }
.fb-cn { font-size: 11px; letter-spacing: 0; font-weight: 400; color: var(--slate-400); margin-left: 2px; }
.fb-desc {
  font-size: 12px; line-height: 1.7; color: var(--slate-500);
  max-width: 320px; margin: 4px 0 0;
}

.footer-tip {
  display: flex; align-items: flex-start; gap: 8px;
  margin-top: 26px; padding: 11px 14px; border-radius: 8px;
  font-size: 11.5px; line-height: 1.7; color: var(--slate-500);
  background: var(--ocean-pale); border: 1px solid var(--border);
}
.footer-tip .el-icon { color: var(--signal); flex-shrink: 0; margin-top: 2px; }
.footer-tip a { color: var(--signal); }

.footer-bottom {
  margin-top: 20px; padding-top: 16px;
  border-top: 1px solid var(--border-soft, var(--border));
  display: flex; align-items: center; gap: 8px; flex-wrap: wrap;
  font-size: 11px; color: var(--slate-400);
}
.fb-sep { opacity: .6; }

@media (max-width: 820px) {
  .footer-grid { grid-template-columns: 1fr 1fr; gap: 22px; }
  .footer-brand { grid-column: 1 / -1; }
  .footer-inner { padding: 26px 16px 18px; }
}
</style>
