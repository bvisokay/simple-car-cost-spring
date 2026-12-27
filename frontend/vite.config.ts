import react from "@vitejs/plugin-react"
import { defineConfig } from "vitest/config"

export default defineConfig({
  plugins: [react()],
  server: {
    // Same origin as production: the browser only ever talks to one host.
    proxy: {
      "/api/v1/insights": "http://localhost:8082",
      "/api": "http://localhost:8081"
    }
  },
  test: {
    environment: "jsdom",
    include: ["src/**/*.test.{ts,tsx}"],
    setupFiles: "src/test-setup.ts"
  }
})
