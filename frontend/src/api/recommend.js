import request from '../utils/request'

const AI_TIMEOUT = 120000

/**
 * AI 推荐对口竞赛（放宽超时至 120s）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function recommendCompetitionsApi() {
  return request.post('/ai/recommend-competitions', null, { timeout: AI_TIMEOUT })
}
