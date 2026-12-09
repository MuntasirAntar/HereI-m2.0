import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";
import tailwindcss from "@tailwindcss/vite";
import { VitePWA } from "vite-plugin-pwa";

export default defineConfig({
  plugins: [
    react(),
    tailwindcss(),
    VitePWA({
      strategies: "injectManifest",
      srcDir: "src",
      filename: "sw.ts",
      registerType: "autoUpdate",
      includeAssets: ["icons/icon.svg", "icons/icon-192.png", "icons/icon-512.png"],
      manifest: {
        name: "HereI'am Location Sharing",
        short_name: "HereI'am",
        description: "Private, consent-based location sharing with your circle.",
        theme_color: "#0866e8",
        background_color: "#f4f8ff",
        display: "standalone",
        orientation: "portrait",
        start_url: "/",
        scope: "/",
        icons: [
          { src: "/icons/icon-192.png", sizes: "192x192", type: "image/png", purpose: "any" },
          { src: "/icons/icon-512.png", sizes: "512x512", type: "image/png", purpose: "any maskable" },
          { src: "/icons/icon.svg", sizes: "any", type: "image/svg+xml", purpose: "any maskable" }
        ]
      },
      injectManifest: {
        globPatterns: ["**/*.{js,css,html,svg,png,woff2}"],
        maximumFileSizeToCacheInBytes: 3_000_000
      }
    })
  ],
  build: {
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            { name: "firebase-auth", test: /node_modules[\\/](@firebase[\\/]auth|firebase[\\/]auth)/ },
            { name: "firebase-firestore", test: /node_modules[\\/](@firebase[\\/]firestore|firebase[\\/]firestore)/ },
            { name: "firebase-core", test: /node_modules[\\/](@?firebase|@grpc|@protobufjs|protobufjs)/ },
            { name: "leaflet", test: /node_modules[\\/](leaflet|react-leaflet|@react-leaflet)/ },
            { name: "react", test: /node_modules[\\/](react|react-dom|scheduler)/ },
            { name: "icons", test: /node_modules[\\/]lucide-react/ }
          ]
        }
      }
    }
  },
  server: { host: "0.0.0.0", port: 3000, allowedHosts: true }
});
