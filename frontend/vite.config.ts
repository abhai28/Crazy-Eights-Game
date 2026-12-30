import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  build: {
    outDir: "../target/generated-resources/frontend",
    emptyOutDir: true,
    license: { fileName: "third-party-licenses.md" },
  },
  server: {
    proxy: {
      "/game": {
        target: "ws://localhost:8080",
        ws: true,
        rewriteWsOrigin: true,
      },
    },
  },
});
