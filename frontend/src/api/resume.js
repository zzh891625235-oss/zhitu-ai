import request from '../utils/request'

const AI_TIMEOUT = 120000

/**
 * AI 生成简历（放宽超时至 120s）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function generateResumeApi() {
  return request.post('/ai/generate-resume', null, { timeout: AI_TIMEOUT })
}

/**
 * 获取当前简历
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getResumeApi() {
  return request.get('/resume')
}

/**
 * 保存在线编辑后的简历（PUT /resume，后端按白名单清洗字段）
 * @param {object} data 简历内容
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function saveResumeApi(data) {
  return request.put('/resume', data)
}
