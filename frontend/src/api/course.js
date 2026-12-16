import request from '../utils/request'

/**
 * 按专业查询课程地图
 * @param {number} [majorId] 专业 ID，默认 1
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getCoursesApi(majorId = 1) {
  return request.get('/courses', { params: { majorId } })
}

/**
 * 课程详情
 * @param {number|string} id 课程 ID
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getCourseDetailApi(id) {
  return request.get(`/courses/${id}`)
}

/**
 * 更新课程学习进度
 * @param {number|string} courseId 课程 ID
 * @param {number} progress 进度百分比
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function updateProgressApi(courseId, progress) {
  return request.post(`/courses/${courseId}/progress`, { progress })
}
