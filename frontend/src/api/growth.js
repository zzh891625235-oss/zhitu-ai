import request from '../utils/request'

/**
 * 成长档案汇总（记录、统计、分类）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getArchiveApi() {
  return request.get('/growth/archive')
}

/**
 * 新增一条成长记录
 * @param {object} data 记录内容（recordType / title / content 等）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function addGrowthRecordApi(data) {
  return request.post('/growth/record', data)
}
