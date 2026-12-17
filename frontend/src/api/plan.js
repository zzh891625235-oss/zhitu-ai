import request from '../utils/request'

// AI 生成类接口放宽超时，避免真实大模型耗时超过全局 30s 被 axios 提前掐断
const AI_TIMEOUT = 120000

/**
 * AI 生成四年规划（AI 接口放宽超时至 120s）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function generatePlanApi() {
  return request.post('/ai/generate-plan', null, { timeout: AI_TIMEOUT })
}

/**
 * 获取四年规划
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getPlanApi() {
  return request.get('/plan/four-year')
}

/**
 * 按最新竞赛库重新生成某一学年的竞赛建议（AI 优先，无 Key 时按专业相关度兜底）
 * @param {string} grade freshman / sophomore / junior / senior
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function refreshPlanCompetitionsApi(grade) {
  return request.post('/plan/four-year/competitions/refresh', { grade }, { timeout: AI_TIMEOUT })
}

/**
 * 手动保存某一学年的竞赛建议列表
 * @param {string} grade freshman / sophomore / junior / senior
 * @param {string[]} competitions 竞赛名称列表
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function updatePlanCompetitionsApi(grade, competitions) {
  return request.put('/plan/four-year/competitions', { grade, competitions })
}
