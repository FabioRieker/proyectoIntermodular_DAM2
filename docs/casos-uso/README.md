# Casos de uso

Cada caso incluye actor, precondiciones, flujo principal, flujos alternativos, postcondiciones y su
diagrama de flujo (Mermaid, se ve directamente en GitHub).

| Caso | Fichero | Responsable | Estado |
|---|---|---|---|
| CU-01. Autenticación | [autenticacion.md](autenticacion.md) | Fabio | Hecho |
| CU-02. Ciclo de vida de una vulnerabilidad (remediación y nueva valoración CVSS) | [ciclo-vulnerabilidad.md](ciclo-vulnerabilidad.md) | Fabio | Hecho |
| CU-03. Gestión de activos | [gestion-activos.md](gestion-activos.md) | Ricardo | Hecho |
| CU-04. Importación masiva JSON (validación y rollback) | [importacion-json.md](importacion-json.md) | Ricardo | Hecho |

Los códigos habituales son `400` para datos inválidos, `401` para peticiones sin autenticación válida,
`403` para un rol sin permiso, `404` para un recurso inexistente y `409` para un conflicto. En la
importación JSON, un duplicado detectado al procesar una fila se devuelve como `400` y revierte el lote.
