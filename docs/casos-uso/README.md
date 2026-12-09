# Casos de uso

Cada caso incluye actor, precondiciones, flujo principal, flujos alternativos, postcondiciones y su
diagrama de flujo (Mermaid, se ve directamente en GitHub).

| Caso | Fichero | Responsable | Estado |
|---|---|---|---|
| CU-01. Autenticación | [autenticacion.md](autenticacion.md) | Fabio | Hecho |
| CU-02. Ciclo de vida de una vulnerabilidad (remediación y nueva valoración CVSS) | [ciclo-vulnerabilidad.md](ciclo-vulnerabilidad.md) | Fabio | Hecho |
| CU-03. Gestión de activos | `gestion-activos.md` | Ricardo | Pendiente |
| CU-04. Importación masiva JSON (validación y rollback) | `importacion-json.md` | Ricardo | Pendiente |

Los códigos de respuesta siguen la misma regla en toda la API: `400` datos inválidos, `401` sin sesión,
`403` rol sin permiso, `404` no existe y `409` conflicto (duplicado o cambio simultáneo).
