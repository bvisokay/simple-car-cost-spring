import { defineConfig } from "@playwright/test"

// Runs against an already running stack: docker compose up --build
export default defineConfig({
  testDir: "e2e",
  use: { baseURL: process.env.BASE_URL ?? "http://localhost:8080", screenshot: "only-on-failure" }
})
