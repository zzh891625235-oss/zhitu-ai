/**
 * 运行时主题色读取。
 * ECharts / Canvas 这类离开 CSS 渲染管线的场景不认 CSS 变量，
 * 需要把当前主题下的真实色值读出来再交给它们。
 */
export function cssVar(name, fallback = '') {
  try {
    const v = getComputedStyle(document.documentElement).getPropertyValue(name).trim()
    return v || fallback
  } catch (e) {
    return fallback
  }
}

/** 当前主题主色（如 #8BC34A） */
export function signalColor() {
  return cssVar('--signal', '#8BC34A')
}

/** 当前主题主色的 RGB 三元组字符串（如 '139,195,74'） */
export function signalRgb() {
  return cssVar('--signal-rgb', '139,195,74')
}

/** 当前主题主色 + 指定透明度 → rgba 字符串 */
export function signalAlpha(alpha) {
  return `rgba(${signalRgb()},${alpha})`
}
