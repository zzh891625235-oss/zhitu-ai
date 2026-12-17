import request from '../utils/request'

/**
 * 获取当前学习计划
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getStudyPlanApi() {
  return request.get('/study-plan')
}

/**
 * 生成学习计划
 * @param {number} [days] 计划天数，默认 7
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function generateStudyPlanApi(days = 7) {
  return request.post('/study-plan/generate', null, { params: { days } })
}

/**
 * 学习打卡 / 记录学习时长（同一课程重复打卡会累加而非报错）
 * @param {object} data 打卡内容（content / minutes / courseId）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function recordStudyApi(data) {
  return request.post('/study-plan/record', data)
}

/**
 * 最近学习打卡记录（每次打卡一条，按时间倒序）
 * @param {number} [limit] 返回条数上限，默认 20
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getStudyRecordsApi(limit = 20) {
  return request.get('/study-plan/records', { params: { limit } })
}
