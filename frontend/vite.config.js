import { fileURLToPath, URL } from 'node:url'
import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  return {
    plugins: [vue()],
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) }
    },
    server: {
      port: 5173,
      // When the Spring Boot backend runs locally, /api calls are forwarded to it.
      proxy: {
        '/api': {
          target: env.VITE_API_PROXY_TARGET || 'http://localhost:8080',
          changeOrigin: true,
          // Through the proxy the browser call is same-origin, so drop Origin: otherwise Spring treats it as a
          // cross-origin call and its CORS rule (one origin, GET/POST only) rejects PUT/DELETE and other ports.
          configure: proxy => proxy.on('proxyReq', req => req.removeHeader('origin'))
        },
        '/uploads': {
          target: env.VITE_API_PROXY_TARGET || 'http://localhost:8080',
          changeOrigin: true
        }
      }
    }
  }
})
