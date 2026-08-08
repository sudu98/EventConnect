import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import path from 'node:path'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      '@': path.resolve(import.meta.dirname, './src'),
    },
  },
  server: {
    // 4200 matches esewa.redirect-url and app.websocket.allowed-origins in the
    // backend's application.properties, so no server-side config change needed.
    port: 4200,
    proxy: {
      // Spring Boot backend. Keeps the browser same-origin in dev so CORS
      // and the JWT Authorization header behave exactly like production.
      // EC_BACKEND repoints it at the throwaway demo instance without editing
      // this file; see e2e-demo/README.md.
      '/api': {
        target: process.env.EC_BACKEND ?? 'http://localhost:8080',
        changeOrigin: true,
      },
      // STOMP notifications. Same-origin in dev so the browser never has to
      // deal with a cross-origin WebSocket.
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,
        changeOrigin: true,
      },
    },
  },
})
