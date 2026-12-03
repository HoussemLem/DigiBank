import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

// The browser only talks to http://localhost:3000; Vite forwards the calls.
//   /api, /actuator -> notification-alert-service (default :8087, or the gateway with VITE_API_TARGET)
//   /realms         -> Keycloak :8180 (changeOrigin keeps the token issuer = http://localhost:8180/...)
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const apiTarget = env.VITE_API_TARGET || 'http://localhost:8087';
  const keycloakTarget = env.VITE_KEYCLOAK_TARGET || 'http://localhost:8180';
  return {
    plugins: [react()],
    server: {
      port: 3000,
      strictPort: true,
      proxy: {
        '/api': { target: apiTarget, changeOrigin: true },
        '/actuator': { target: apiTarget, changeOrigin: true },
        '/realms': { target: keycloakTarget, changeOrigin: true },
      },
    },
  };
});
