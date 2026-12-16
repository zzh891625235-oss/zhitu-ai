import request from '../utils/request'

/**
 * 通知列表（最新 20 条）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getNotificationsApi() {
  return request.get('/notifications')
}

/**
 * 未读数量
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getUnreadCountApi() {
  return request.get('/notifications/unread-count')
}

/**
 * 标记单条已读
 * @param {number|string} id 通知 ID
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function markReadApi(id) {
  return request.put(`/notifications/${id}/read`)
}

/**
 * 全部标记已读
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function markAllReadApi() {
  return request.put('/notifications/read-all')
}
