import { defineConfig } from 'vite';

const backend = 'http://127.0.0.1:8084';
const proxy = { '/api': { target: backend, changeOrigin: true }, '/actuator': { target: backend, changeOrigin: true } };

export default defineConfig({
  esbuild: { jsx: 'automatic' },
  server: { host: '127.0.0.1', port: 5173, strictPort: true, proxy },
  preview: { host: '127.0.0.1', port: 4173, strictPort: true, proxy }
});
