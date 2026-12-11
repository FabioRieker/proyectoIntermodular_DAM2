# CU-04. Importación masiva JSON

| Campo | Descripción |
|---|---|
| Actores | ADMIN para cargar el catálogo. ANALYST o ADMIN para importar vulnerabilidades. |
| Endpoints | `POST /api/catalog/import` y `POST /api/vulnerabilities/import`. Ambos reciben `multipart/form-data`. |
| Precondiciones | El usuario envía un JWT válido. Para importar vulnerabilidades, los activos referenciados ya deben existir. |
| Postcondiciones | El catálogo o el lote de vulnerabilidades queda guardado al completarse su transacción. Si falla una fila, se revierte la operación en curso y se conservan los datos que ya existían. |

## Flujo principal

### Cargar el catálogo

1. Si falta el catálogo, un ADMIN envía [providers.json](../../data/providers.json) y [assets.json](../../data/assets.json) a `POST /api/catalog/import`, en las partes `providers` y `assets`.
2. El servicio carga los proveedores antes que los activos en la misma transacción. Resuelve el propietario por correo y el proveedor por código cuando se indica uno.
3. La API responde `200` con `{"result":"Catálogo cargado"}`. El catálogo queda disponible para las importaciones de vulnerabilidades.

### Importar vulnerabilidades

1. El analista envía [vulnerabilities.json](../../data/vulnerabilities.json) a `POST /api/vulnerabilities/import`, en la parte `file`. El fichero de ejemplo contiene 20 casos.
2. La API guarda la subida en un fichero temporal y pasa al servicio el correo del usuario autenticado, que figura como autor de la primera valoración.
3. El servicio abre una transacción y lee el array en orden. Cada fila incluye identificador, título, descripción, fecha de detección, códigos de activo, estado inicial `ABIERTA` y una primera valoración CVSS Base 3.1. El registro comprueba que exista al menos un activo, que todos los códigos de activo existan y que la nota coincida con el vector.
4. Por cada fila válida, el servicio registra el caso, sus enlaces y la valoración, y ejecuta `flush()` para detectar errores de escritura en esa fila. Las escrituras siguen dentro de la transacción.
5. Si todas las filas son válidas, la transacción se confirma. Con el fichero de ejemplo, la API responde `200` con `{"imported":20}`.

## Flujos alternativos

| Punto | Situación | Respuesta |
|---|---|---|
| Cargar 1 / Importar 1 | Falta un JWT válido | `401` |
| Cargar 1 / Importar 1 | El rol carece de permiso para el endpoint | `403` |
| Cargar 1 / Importar 2 | Un fichero subido está vacío | `400` con el nombre de la parte |
| Cargar 2 | Una fila del catálogo falla, por ejemplo por un código duplicado o una referencia inexistente | `400`. Se revierten tanto los proveedores como los activos de esa carga. |
| Importar 3 | El JSON está mal formado o la raíz no es un array | `400` con el motivo |
| Importar 3–4 | Una fila falla por sus datos o al escribir, por ejemplo por un activo inexistente, una valoración inválida o un identificador duplicado | Se detiene el recorrido y se revierte el lote entero. La API devuelve `400` con el número de registro desde 1, el identificador si está disponible y el motivo. |

[vulnerabilities-invalid.json](../../data/vulnerabilities-invalid.json) tiene dos casos. `VFU-IMP-ROLLBACK-1` es válido y llega a escribirse en la transacción. El segundo, `VFU-IMP-ROLLBACK-2`, apunta a `ACTIVO-INEXISTENTE`. Al fallar el segundo se revierte el primero. Los 20 casos cargados en la solicitud anterior permanecen en la base.

El analista recibe este cuerpo de error:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Error en el registro 2 (VFU-IMP-ROLLBACK-2): Activos inexistentes: ACTIVO-INEXISTENTE",
  "path": "/api/vulnerabilities/import"
}
```

## Diagrama de flujo

```mermaid
flowchart TD
    A([Usuario selecciona los JSON]) --> B{¿JWT válido?}
    B -- No --> E401["401 Unauthorized"]
    B -- Sí --> C{¿Qué quiere cargar?}
    C -- Catálogo --> D{¿ADMIN?}
    D -- No --> E403["403 Forbidden"]
    D -- Sí --> E["POST /api/catalog/import<br/>providers + assets"]
    E --> F["Una transacción<br/>Primero proveedores, después activos"]
    F -- Falla una fila --> R["Rollback de toda la operación"]
    F -- Correcto --> G(["200 OK · Catálogo cargado"])
    C -- Vulnerabilidades --> H{¿ADMIN o ANALYST?}
    H -- No --> E403
    H -- Sí --> I["POST /api/vulnerabilities/import<br/>file + JWT"]
    I --> J{¿Fichero legible con un array JSON?}
    J -- No --> E400a["400 · Motivo del error en el fichero"]
    J -- Sí --> K["Recorrer filas en una transacción"]
    K --> L{¿Quedan filas?}
    L -- Sí --> M["Validar fila, registrar y ejecutar flush"]
    M -- Correcto --> L
    M -- Falla la fila --> N["Detener el lote<br/>Conservar posición, identificador y motivo"]
    N --> R
    R --> E400b["400 Bad Request · Detalle del fallo"]
    L -- No --> O["Confirmar la transacción"]
    O --> P(["200 OK · Número de casos importados"])
```
