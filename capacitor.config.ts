import type { CapacitorConfig } from "@capacitor/cli";

const config: CapacitorConfig = {
  appId: "com.hereiam.location",
  appName: "HereI'am",
  webDir: "dist",
  plugins: {
    FirebaseAuthentication: {
      providers: ["google.com"]
    }
  },
  experimental: {
    ios: {
      spm: {
        swiftToolsVersion: "6.1",
        packageTraits: {
          "@capacitor-firebase/authentication": ["Google"]
        }
      }
    }
  }
};

export default config;
