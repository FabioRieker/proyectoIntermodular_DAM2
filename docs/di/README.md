# Desarrollo de Interfaces (DI) · Integrante 3

Documentación de la interfaz de VulnFollowUp: bocetos, guía de estilo y cliente web (Ionic + Angular).

## 1. Wireframes

Los bocetos de las pantallas se dibujan en Figma y se exportan a [`wireframes/`](wireframes/) y a
[`docs/ui/`](../ui/). El enlace de Figma está en la sección «UI/UX Design & Prototypes» del README principal.

| Pantalla | Ruta de la API |
|---|---|
| Login | `POST /api/auth/login` |
| Dashboard | `GET /api/dashboard/summary` |
| Listado de vulnerabilidades | `GET /api/vulnerabilities` |
| Detalle y cambio de estado (CU4) | `GET /api/vulnerabilities/{identifier}`, `PATCH /api/vulnerabilities/{identifier}/status` |
| Alta de vulnerabilidad (CU3) | `POST /api/vulnerabilities` |
| Activos y alta de activo (CU2) | `GET /api/assets`, `POST /api/assets` |
| Proveedores TIC | `GET /api/providers` |
| Móvil: listado en tarjetas | `GET /api/vulnerabilities` |

## 2. Guía de estilo

Ver [guia-estilo.md](guia-estilo.md): colores con su contraste medido, tipografía, componentes,
diseño adaptable y los criterios WCAG 2.1 AA aplicados.

## 3. Aplicación web (Ionic + Angular)

Ver [cliente-web.md](cliente-web.md): capturas de las pantallas y decisiones técnicas.

La app Android, hecha con el mismo código, está documentada en [`docs/pmdm/`](../pmdm/).
