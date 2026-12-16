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
