import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'

export default defineConfig({
  plugins: [
    vue(),
    {
      name: 'markdown-it-punycode-fix',
      enforce: 'pre',
      transform(code, id) {
        // Fix punycode require in markdown-it and related packages
        if (id.includes('markdown-it') || id.includes('linkify-it')) {
          // Replace punycode require with a stub
          const punycodeRequire = /require\(['"]punycode['"]\)/g
          if (punycodeRequire.test(code)) {
            return code.replace(punycodeRequire, '({ toASCII: (s) => s, toUnicode: (s) => s, encode: (s) => s, decode: (s) => s })')
          }
        }
      },
    },
  ],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src')
    }
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/images': {
        target: 'http://localhost:8080',
        changeOrigin: true
      },
      '/ws': {
        target: 'ws://localhost:8080',
        ws: true,
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/ws/, '/api/ws')
      }
    }
  },
  build: {
    outDir: 'dist',
    assetsDir: 'assets',
    sourcemap: false
  }
})
