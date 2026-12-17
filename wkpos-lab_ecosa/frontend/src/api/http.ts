import axios from 'axios'

// 所有请求都走相对路径 /api，开发时由 vite.config.ts 的 proxy 转发到 8090
export const http = axios.create({
  baseURL: '/api',
  timeout: 10_000,
})
