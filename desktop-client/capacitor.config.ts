import type { CapacitorConfig } from '@capacitor/cli';

// La app Android reutiliza el mismo código web (desktop-client).
// El proyecto nativo de Android se genera en la carpeta android-app/ del repositorio.
const config: CapacitorConfig = {
  appId: 'com.vulnfollowup.app',
  appName: 'VulnFollowUp',
  webDir: 'dist/desktop-client/browser',
  android: {
    path: '../android-app'
  }
};

export default config;
