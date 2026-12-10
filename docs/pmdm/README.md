# PMDM · App Android de VulnFollowUp

La app Android usa el mismo código que el cliente web (`desktop-client/`), empaquetado con **Capacitor 8**. El proyecto nativo está en `android-app/`.

## Funciones móviles
- Vistas adaptadas al móvil: las tablas se ven como tarjetas y los filtros se pliegan.
- Caché sin conexión: los datos de la última consulta se guardan en el dispositivo y se muestran si no hay red, con un aviso.
- Mismos roles que la web: el VIEWER no puede cambiar estados.

## Cómo generar la app
1. Arrancar el backend: `docker compose --profile app up -d`
2. En `desktop-client/`: `npm run build:android` (compila la web con la API `http://10.0.2.2:8080/api` y la copia a `android-app/`)
3. Abrir `android-app/` en Android Studio y ejecutar en el emulador.
4. APK: Build → Generate App Bundles or APKs → Generate APKs (`app-debug.apk`). La APK no se sube al repositorio.

## Capturas del emulador (Medium Phone API 37)
| Dashboard | Listado |
|---|---|
| ![Dashboard](capturas/01-dashboard.png) | ![Listado](capturas/02-listado.png) |

| Detalle y cambio de estado (CU4) | Sin conexión (modo avión) |
|---|---|
| ![Detalle](capturas/03-detalle-cu4.png) | ![Sin conexión](capturas/04-sin-conexion.png) |
