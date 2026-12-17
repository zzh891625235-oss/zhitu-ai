import request from '../utils/request'

/**
 * 竞赛库列表（支持分类、关键词、状态过滤）
 * @param {object} [params] 查询参数
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getCompetitionsApi(params = {}) {
  return request.get('/competitions', { params })
}

/**
 * 竞赛详情
 * @param {number|string} id 竞赛 ID
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getCompetitionDetailApi(id) {
  return request.get(`/competitions/${id}`)
}

/**
 * 我已加入四年规划的竞赛（含所属学年）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getCompetitionPlanApi() {
  return request.get('/competition-plan')
}

/**
 * 把竞赛加入指定学年（大一 / 大二 / 大三 / 大四）
 * @param {number} competitionId 竞赛 ID
 * @param {string} grade freshman / sophomore / junior / senior
 * @returns {Promise<object>} 统一响应体 {code,message,data}，data 为加入后的完整列表
 */
export function joinCompetitionPlanApi(competitionId, grade) {
  return request.post('/competition-plan', { competitionId, grade })
}

/**
 * 从成长规划中移出某场竞赛
 * @param {number} competitionId 竞赛 ID
 * @returns {Promise<object>} 统一响应体 {code,message,data}，data 为移出后的完整列表
 */
export function removeCompetitionPlanApi(competitionId) {
  return request.delete(`/competition-plan/${competitionId}`)
}
