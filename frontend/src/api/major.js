import request from '../utils/request'

/**
 * 专业清单（175 个专业，供档案初始化与课程地图使用）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getMajorsApi() {
  return request.get('/majors')
}
