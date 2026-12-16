import request from '../utils/request'

// ============================================================
// Agent（工具调用 + RAG + 安全护栏）
// ============================================================

/**
 * 统一响应体：request 响应拦截器已把 axios 的 AxiosResponse 剥成业务体
 * @typedef {{code: number, message: string, data: *}} ApiResult
 */

/**
 * Agent 流式事件回调集合（所有回调可选）
 * @typedef {Object} AgentHandlers
 * @property {function(string, string=):void} [onStatus]
 * @property {function(Array):void} [onCitations]
 * @property {function(string, string=):void} [onMode]
 * @property {function(Object):void} [onToolCall]
 * @property {function(Object):void} [onToolResult]
 * @property {function(string):void} [onDelta]
 * @property {function(Object):void} [onVerify]
 * @property {function(Object):void} [onDone]
 * @property {function(string):void} [onBlocked]
 * @property {function(string):void} [onError]
 */

/**
 * 工具清单：OpenAI tools 协议 + MCP inputSchema 双形态
 * @returns {Promise<ApiResult>} 统一响应体，data 为 OpenAI tools / MCP inputSchema 双形态定义
 */
export function getAgentToolsApi() {
  return request.get('/agent/tools')
}

/**
 * 直接执行一次工具调用（对接外部 MCP 客户端 / 单独调试某个工具）
 * @param {string} name 工具名，见 TOOL_LABELS
 * @param {object} [args] 工具入参
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function invokeAgentToolApi(name, args = {}) {
  return request.post('/agent/tools/invoke', { name, arguments: args })
}

/**
 * RAG 索引统计，用于确认检索真的在工作
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getRagStatsApi() {
  return request.get('/agent/rag-stats')
}

/**
 * Agent 流式对话（NDJSON 事件流）。
 *
 * 与普通对话（/api/ai/chat-stream）的区别：这里除了正文 delta，
 * 还会收到 RAG 引用、工具调用轨迹、事实校验结果三类事件，
 * 前端据此把「AI 是怎么得到这个答案的」完整展示出来。
 *
 * @param {string} question 问题
 * @param {string} scene    场景：GENERAL / LEARNING / CAREER / COMPETITION / INTERVIEW
 * @param {AgentHandlers} [handlers] 事件回调集合，见文件首部 AgentHandlers 定义
 * @returns {Promise<boolean>} 事件流完整消费后返回 true；401 或网络异常时抛错
 */
export async function agentStreamApi(question, scene = 'GENERAL', handlers = {}) {
  const token = localStorage.getItem('token')
  const response = await fetch('/api/agent/chat-stream', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {})
    },
    body: JSON.stringify({ question, scene })
  })

  if (response.status === 401) {
    localStorage.removeItem('token')
    window.location.href = '/login'
    throw new Error('登录状态已失效')
  }
  if (!response.ok || !response.body) {
    throw new Error(`请求失败（HTTP ${response.status}）`)
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  for (;;) {
    const { done, value } = await reader.read()
    if (done) break

    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split('\n')
    buffer = lines.pop()

    for (const line of lines) {
      const trimmed = line.trim()
      if (!trimmed) continue
      let node
      try {
        node = JSON.parse(trimmed)
      } catch (e) {
        continue
      }
      dispatchAgentEvent(node, handlers)
    }
  }
  return true
}

/**
 * 把单个 NDJSON 事件分发给对应的回调
 * @param {Object} node 已解析的事件对象，type 决定分发目标
 * @param {AgentHandlers} h 回调集合
 * @returns {void}
 */
function dispatchAgentEvent(node, h) {
  switch (node.type) {
    case 'status':
      h.onStatus && h.onStatus(node.text || '', node.phase)
      break
    case 'citations':
      h.onCitations && h.onCitations(node.items || [])
      break
    case 'mode':
      h.onMode && h.onMode(node.mode, node.text || '')
      break
    case 'tool_call':
      h.onToolCall && h.onToolCall(node)
      break
    case 'tool_result':
      h.onToolResult && h.onToolResult(node)
      break
    case 'delta':
      h.onDelta && h.onDelta(node.text || '')
      break
    case 'verify':
      h.onVerify && h.onVerify(node)
      break
    case 'done':
      h.onDone && h.onDone(node)
      break
    case 'blocked':
      h.onBlocked && h.onBlocked(node.reason || '')
      break
    case 'error':
      h.onError && h.onError(node.text || 'AI 服务异常')
      break
    default:
      break
  }
}

// ============================================================
// 多模态（图片识别自动录入）
// ============================================================

/**
 * 当前环境是否支持图像理解
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function getVisionCapabilityApi() {
  return request.get('/multimodal/capability')
}

/**
 * 上传证书 / 奖状图片，由视觉模型抽取字段
 * @param {File} file 图片文件（multipart/form-data，超时放宽至 120s）
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function parseImageApi(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/multimodal/parse', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 120000
  })
}

/**
 * 把核对过的识别结果写入成长档案
 * @param {object} data 人工核对后的字段
 * @returns {Promise<object>} 统一响应体 {code,message,data}
 */
export function commitImageRecordApi(data) {
  return request.post('/multimodal/commit', data)
}

/** 工具名的中文展示 */
export const TOOL_LABELS = {
  get_student_profile: '读取学籍档案',
  get_ability_portrait: '读取能力画像',
  list_courses_with_progress: '查询课程进度',
  find_competitions: '检索对口竞赛',
  get_study_progress: '查询计划执行情况',
  get_growth_records: '盘点成长档案',
  search_knowledge_base: '检索知识库',
  get_four_year_plan: '读取四年规划'
}

/** 数据来源的中文展示 */
export const SOURCE_LABELS = {
  competition: '竞赛库',
  course: '课程库',
  major: '专业库',
  corpus: '成长方法'
}
