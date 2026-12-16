import request from '../utils/request'

/**
 * 登录并换取 JWT
 * @param {string} phone 手机号
 * @param {string} password 密码
 * @returns {Promise<object>} 统一响应体，data 含 token / role / nickname
 */
export function loginApi(phone, password) {
  return request.post('/auth/login', { phone, password })
}

/**
 * 注册新账号
 * @param {object} data 注册表单（phone / password / nickname）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function registerApi(data) {
  return request.post('/auth/register', data)
}

/**
 * 读取当前登录用户的基本信息
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getUserProfileApi() {
  return request.get('/user/profile')
}

// 说明：微信登录（/auth/wechat/*）目前尚未实现。
// 这里原本保留了 3 个调用该接口的函数，但后端并没有对应路由，
// 属于「调用必定 404」的死代码，已移除以免误导。
// 若后续要接入，需要先申请微信开放平台资质，然后：
//   1. 后端实现 /auth/wechat/url 与 /auth/wechat/login 两个接口
//   2. 前端新增回调页接收 code 并换取 token
