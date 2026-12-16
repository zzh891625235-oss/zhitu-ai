import request from '../utils/request'

/**
 * 平台总览统计（用户、内容、AI 使用量、注册趋势）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getAdminStatsApi() {
  return request.get('/admin/stats')
}

/**
 * 用户列表：支持关键词搜索与分页
 * @param {object} [params] 查询参数（关键词、页码、每页条数）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getAdminUsersApi(params = {}) {
  return request.get('/admin/users', { params })
}

/**
 * 修改用户角色（对方需重新登录后生效）
 * @param {number|string} id 用户 ID
 * @param {string} role 目标角色
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function updateUserRoleApi(id, role) {
  return request.put(`/admin/users/${id}/role`, { role })
}

/**
 * 删除用户及其全部关联数据
 * @param {number|string} id 用户 ID
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function deleteUserApi(id) {
  return request.delete(`/admin/users/${id}`)
}
