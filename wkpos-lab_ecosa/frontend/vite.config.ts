import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5174,
    // 和 SCM 的 frontend/vite.config.ts 一样：前端只请求相对路径 /api/...，
    // 由 Vite 开发服务器转发给后端（Spring Boot 跑在 8090），这样就不会触发 CORS。
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8090',
        changeOrigin: true,
      },
    },
  },
})
