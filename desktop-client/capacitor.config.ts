import type { CapacitorConfig } from '@capacitor/cli';

// La app Android reutiliza el mismo código web (desktop-client).
// El proyecto nativo de Android se genera en la carpeta android-app/ del repositorio.
const config: CapacitorConfig = {
  appId: 'com.vulnfollowup.app',
  appName: 'VulnFollowUp',
  webDir: 'dist/desktop-client/browser',
  server: {
    // Origen http://localhost: es uno de los que el backend ya permite en CORS
    androidScheme: 'http',
    // Permite llamar al backend por http en local (en producción iría por https)
    cleartext: true
  },
  android: {
    path: '../android-app'
  }
};

export default config;
