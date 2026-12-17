import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  define: {
    // Set to 'true' (or run with VITE_ENABLE_MOCK_LOGIN=true) to enable Demo Role Quick-Fill on Sign In
    'import.meta.env.VITE_ENABLE_MOCK_LOGIN': JSON.stringify(
      process.env.VITE_ENABLE_MOCK_LOGIN ?? 'false',
    ),
  },
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8085',
        changeOrigin: true,
      },
    },
  },
});
