import { ref } from 'vue'

/**
 * 深浅主题切换。
 * 默认深色（与设计系统一致），用户切换到浅色后写入 localStorage，
 * 下次打开由 main.js 在挂载前恢复，避免首屏闪一下深色。
 */
const STORAGE_KEY = 'zhitu_theme'
export const theme = ref('dark') // 'dark' | 'light'

export function applyTheme(value) {
  const mode = value === 'light' ? 'light' : 'dark'
  theme.value = mode
  const root = document.documentElement
  if (mode === 'light') root.classList.add('theme-light')
  else root.classList.remove('theme-light')
  try { localStorage.setItem(STORAGE_KEY, mode) } catch (e) { /* 隐私模式忽略 */ }
}

export function initTheme() {
  let saved = 'dark'
  try { saved = localStorage.getItem(STORAGE_KEY) || 'dark' } catch (e) { /* 忽略 */ }
  applyTheme(saved)
}

export function toggleTheme() {
  applyTheme(theme.value === 'light' ? 'dark' : 'light')
  return theme.value
}
