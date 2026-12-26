import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// Dev server binds 0.0.0.0 and proxies API + WebSocket to the backend,
// so the browser never needs to call localhost directly.
export default defineConfig({
  plugins: [react()],
  server: {
    host: '0.0.0.0',
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,
        changeOrigin: true,
      },
    },
  },
  preview: {
    host: '0.0.0.0',
    port: 5173,
  },
})
