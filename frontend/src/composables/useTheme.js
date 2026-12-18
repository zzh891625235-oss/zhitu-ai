import { ref } from 'vue'

/**
 * 多主题系统。
 * 默认「深色」（与设计系统一致），其余主题通过给 <html> 加 class 覆写 CSS 变量实现：
 *   dark    → 无 class（默认）
 *   light   → html.theme-light
 *   ocean   → html.theme-ocean   海雾蓝
 *   violet  → html.theme-violet  星尘紫
 *   amber   → html.theme-amber   落日橙
 * 用户选择写入 localStorage，下次打开由 main.js 在挂载前恢复，避免首屏闪色。
 */
const STORAGE_KEY = 'zhitu_theme'

export const THEMES = [
  { id: 'dark',   name: '深林绿', desc: '默认 · 静谧玻璃', swatch: ['#030303', '#8BC34A'] },
  { id: 'light',  name: '明亮白', desc: '清爽浅色',       swatch: ['#eef1f5', '#4e9a20'] },
  { id: 'ocean',  name: '海雾蓝', desc: '冷静蓝调',       swatch: ['#04070c', '#4FA8E0'] },
  { id: 'violet', name: '星尘紫', desc: '梦幻紫调',       swatch: ['#07050c', '#B18CFF'] },
  { id: 'amber',  name: '落日橙', desc: '温暖橙调',       swatch: ['#0c0705', '#F0A050'] }
]

const VALID = THEMES.map(t => t.id)
export const theme = ref('dark')

export function applyTheme(value) {
  const id = VALID.includes(value) ? value : 'dark'
  theme.value = id
  const root = document.documentElement
  // 先清掉所有主题 class，再按当前主题加新 class（dark 是默认，不需要 class）
  VALID.forEach(t => { if (t !== 'dark') root.classList.remove('theme-' + t) })
  if (id !== 'dark') root.classList.add('theme-' + id)
  try { localStorage.setItem(STORAGE_KEY, id) } catch (e) { /* 隐私模式忽略 */ }
}

export function initTheme() {
  let saved = 'dark'
  try { saved = localStorage.getItem(STORAGE_KEY) || 'dark' } catch (e) { /* 忽略 */ }
  applyTheme(saved)
}

/** 点主题按钮：在深色 / 浅色之间切换（快捷行为），完整主题在弹层里选 */
export function toggleTheme() {
  applyTheme(theme.value === 'light' ? 'dark' : 'light')
  return theme.value
}

export function isLightTheme() {
  return theme.value === 'light'
}
