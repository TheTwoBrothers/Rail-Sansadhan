import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";

// In development every /api call is proxied to the Spring Boot
// server. That keeps the browser on one origin, so the JSESSIONID cookie that
// identifies a passenger works without any CORS setup on the backend.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  const target = env.VITE_API_TARGET || "http://localhost:8080";
  return {
    plugins: [react()],
    server: {
      port: 5173,
      proxy: {
        "/api": { target, changeOrigin: true, cookieDomainRewrite: "" },
      },
    },
  };
});
