import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const backendOrigin = env.VITE_BACKEND_ORIGIN || 'http://localhost:8080/sst-api';

  return {
    plugins: [react()],
    server: {
      port: 5173,
      strictPort: true,
      proxy: {
        // Proxy de desenvolvimento: encaminha /api/* para http://localhost:8080/sst-api/api/*
        '/api': {
          target: backendOrigin,
          changeOrigin: true,
          secure: false
        }
      }
    }
  };
});
