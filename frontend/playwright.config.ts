import { defineConfig } from "@playwright/test";
export default defineConfig({
  testDir: "./e2e",
  timeout: 60000,
  use: {
    baseURL: process.env.XIAOAN_BASE_URL || "http://localhost:5173",
    viewport: { width: 1440, height: 1100 },
  },
  workers: 1,
  reporter: "list",
});
