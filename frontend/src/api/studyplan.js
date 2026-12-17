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

/**
 * 某月学习日历：按天返回打卡记录与学习计划（用于月历视图 + 点击某天查看详情）
 * @param {number} year 年
 * @param {number} month 月（1-12）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getStudyCalendarApi(year, month) {
  return request.get('/study-plan/calendar', { params: { year, month } })
}

/**
 * 学生自己添加一条学习计划（source=SELF，AI 重新规划时不会被覆盖）
 * @param {object} data { date: 'YYYY-MM-DD', content: string }
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function addStudyPlanItemApi(data) {
  return request.post('/study-plan/item', data)
}

/**
 * 修改一条学习计划（改内容 / 标记完成），只能改自己的计划
 * @param {number} id 计划 ID
 * @param {object} data { content?: string, completed?: boolean }
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function updateStudyPlanItemApi(id, data) {
  return request.put(`/study-plan/item/${id}`, data)
}

/**
 * 删除一条学习计划，只能删自己的计划
 * @param {number} id 计划 ID
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function deleteStudyPlanItemApi(id) {
  return request.delete(`/study-plan/item/${id}`)
}
