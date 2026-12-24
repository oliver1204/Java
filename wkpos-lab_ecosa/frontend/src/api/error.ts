import axios from 'axios'

/** 对应后端 GlobalExceptionHandler 返回的 ApiError：{ code, message, path } */
export interface ApiError {
  code: string
  message: string
  path: string
}

/**
 * 后端回了 ApiError 就直接显示它的 message（如"门店 3 下没有订单 99"）。
 * 没有 message 的情况只剩两种：请求根本没到后端（没启动、断网），或者返回体不是 ApiError（比如 vite 代理自己报的 502）。
 */
export function describeError(e: unknown): string {
  if (!axios.isAxiosError<ApiError>(e)) return String(e)
  const message = e.response?.data?.message
  if (message) return message
  if (!e.response || e.response.status >= 500) {
    return '连不上后端：请确认 WkposLabApplication 已经在 8090 端口启动'
  }
  return `请求失败：HTTP ${e.response.status}`
}
