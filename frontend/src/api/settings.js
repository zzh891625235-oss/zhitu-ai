import request from '../utils/request'

/**
 * 读取 AI 服务配置（Key 已脱敏）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getSettingsApi() { return request.get('/settings') }

/**
 * 保存 AI 服务配置
 * @param {object} data 配置项（baseUrl / apiKey / model 等）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function saveSettingsApi(data) { return request.put('/settings', data) }

/**
 * 测试大模型连通性
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function testConnectionApi() { return request.post('/settings/test') }
