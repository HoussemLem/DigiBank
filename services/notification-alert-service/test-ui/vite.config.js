import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

// The browser only talks to http://localhost:3000; Vite forwards the calls.
//   /api               -> API gateway :8080 (-> Eureka -> notification-alert-service). VITE_API_TARGET to change.
//   /actuator          -> the service itself :8087 (health check). VITE_SERVICE_TARGET to change.
//   /gateway/actuator  -> the gateway's own health check
//   /realms            -> Keycloak :8180 (changeOrigin keeps the token issuer = http://localhost:8180/...)
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const apiTarget = env.VITE_API_TARGET || 'http://localhost:8080';
  const serviceTarget = env.VITE_SERVICE_TARGET || 'http://localhost:8087';
  const keycloakTarget = env.VITE_KEYCLOAK_TARGET || 'http://localhost:8180';
  return {
    plugins: [react()],
    server: {
      port: 3000,
      strictPort: true,
      proxy: {
        '/api': { target: apiTarget, changeOrigin: true },
        '/actuator': { target: serviceTarget, changeOrigin: true },
        '/gateway/actuator': {
          target: apiTarget,
          changeOrigin: true,
          rewrite: (path) => path.replace(/^\/gateway/, ''),
        },
        '/realms': { target: keycloakTarget, changeOrigin: true },
      },
    },
  };
});
