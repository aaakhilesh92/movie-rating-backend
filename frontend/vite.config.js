import { defineConfig } from "vitest/config";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  test: {
    environment: "jsdom",
    coverage: {
      provider: "v8",
      reporter: ["text", "lcov"],
      include: ["src/App.jsx"],
    },
  },
  server: {
    proxy: {
      "/api": "http://localhost:8080",
    },
  },
});
