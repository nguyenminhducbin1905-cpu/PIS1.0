/// <reference types="vitest/config" />
import { resolve } from "node:path"
import tailwindcss from "@tailwindcss/vite"
import react from "@vitejs/plugin-react"
import { defineConfig } from "vite"

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      "@": resolve(import.meta.dirname, "./src"),
    },
  },
  server: {
    // Khi chay dev, trinh duyet goi /api tren cung dia chi voi trang web;
    // Vite chuyen tiep sang backend Spring Boot nen khong can cau hinh CORS.
    proxy: {
      "/api": "http://localhost:8080",
    },
  },
  test: {
    // Mui gio "kho" (UTC+14) cho test: ham ngay nao lo dung mui gio trinh duyet se lech ngay va do.
    env: { TZ: "Pacific/Kiritimati" },
  },
})
