# Cliente web Ionic + Angular · Integrante 3

## Capturas

| Login | Dashboard |
|---|---|
| ![Login](capturas/01-login.png) | ![Dashboard](capturas/02-dashboard.png) |

| Listado con filtros y paginación | Detalle y cambio de estado (CU4) |
|---|---|
| ![Listado](capturas/03-listado.png) | ![Detalle](capturas/04-detalle-cu4.png) |

Las capturas de la app en el móvil están en [`docs/pmdm/`](../pmdm/).

## Pantallas y rutas de la API

| Pantalla | Qué hace | Ruta de la API |
|---|---|---|
| Login | Inicia sesión y guarda el token JWT | `POST /api/auth/login` |
| Dashboard | Indicadores, gráficos por severidad y estado, exportación PDF y CSV | `GET /api/dashboard/summary`, `POST /api/reports` |
| Listado | Filtros combinados (estado, severidad, activo, rango CVSS) y paginación | `GET /api/vulnerabilities` |
| Detalle (CU4) | Datos, historial y cambio de estado con responsable, fecha objetivo y evidencia | `GET /api/vulnerabilities/{identifier}`, `PATCH .../status`, `GET .../events` |
| Alta de vulnerabilidad (CU3) | Formulario con validación del vector CVSS | `POST /api/vulnerabilities` |
| Activos (CU2) | Listado y formulario de alta de activo | `GET /api/assets`, `POST /api/assets` |
| Proveedores TIC | Listado de proveedores | `GET /api/providers` |
| Auditoría | Lanza el análisis en segundo plano y muestra su estado | `POST /api/scans`, `GET /api/scans/{id}` |

## Qué se ha hecho

El cliente web es una SPA hecha con Ionic 8 y Angular 20 que consume la API REST del backend. Al iniciar
sesión se guarda el token JWT y un interceptor lo añade a todas las peticiones. La primera pantalla es el
dashboard, con cuatro indicadores (total, críticas, pendientes y vencidas), dos gráficos hechos con Chart.js
y los botones para exportar un informe en PDF o en CSV. Desde el listado se filtran las vulnerabilidades y se
entra al detalle, donde un ADMIN o ANALYST puede cambiar el estado (CU4) siguiendo las transiciones permitidas.
En la pantalla de activos se pueden dar de alta activos nuevos (CU2). Un usuario VIEWER ve todo en solo
lectura: la interfaz le oculta los botones de alta, de cambio de estado y de auditoría.

## Decisiones técnicas

- **Ionic + Angular en vez de dos proyectos separados:** el mismo código sirve para la web y para la app
  Android (Capacitor). Descartamos hacer la app Android nativa en Kotlin porque duplicaría el trabajo.
- **Angular 20 e Ionic 8:** son las versiones compatibles con Node 20, que es el que usa el pipeline de
  GitHub Actions. Ionic 8 es la versión de soporte largo (LTS).
- **Token JWT en localStorage + interceptor:** el interceptor añade la cabecera `Authorization` a todas
  las peticiones; si el servidor responde 401 se cierra la sesión.
- **Roles:** la interfaz oculta los botones al VIEWER, pero la seguridad real la pone el backend (responde 403).
- **Control de concurrencia en el CU4:** el cambio de estado envía la versión de la vulnerabilidad; si otra
  persona la ha cambiado antes, el servidor responde 409 y la pantalla avisa y recarga los datos.
- **Informes en segundo plano:** al exportar, el servidor responde 202 y la app consulta el estado cada segundo
  hasta que el informe está listo. El PDF se genera con la ventana de impresión del navegador.
- **Chart.js:** librería ligera y sin dependencias para los gráficos del dashboard.
- **Caché sin conexión:** las respuestas se guardan en localStorage; si no hay red se muestran los últimos datos
  guardados con un aviso y se desactivan los cambios.
