# CU-02. Ciclo de vida de una vulnerabilidad

Cubre la remediación (CU4 del enunciado) y la nueva valoración CVSS de un caso que ya existe.

## Estados

```mermaid
stateDiagram-v2
    [*] --> ABIERTA: alta o importación
    ABIERTA --> PENDIENTE_DE_REMEDIACION
    PENDIENTE_DE_REMEDIACION --> ABIERTA
    PENDIENTE_DE_REMEDIACION --> RESUELTA: con evidencia
    RESUELTA --> PENDIENTE_DE_REMEDIACION: la corrección no funciona
    RESUELTA --> CERRADA
    CERRADA --> [*]
```

CERRADA es el estado final: el caso ya no se puede modificar ni valorar de nuevo.

## CU-02a. Gestionar la remediación

| Campo | Descripción |
|---|---|
| Actor | ANALYST o ADMIN |
| Endpoint | `PATCH /api/vulnerabilities/{id}/status` |
| Precondiciones | El usuario ha iniciado sesión. La vulnerabilidad existe y el cliente ha cargado su detalle, que incluye el número de `version`. |
| Postcondiciones | El caso guarda el nuevo estado, responsable o fecha objetivo. Queda un evento en el historial (`remediation_events`) con el autor sacado del token, el comentario y la evidencia. |

### Flujo principal

1. El analista abre el detalle de la vulnerabilidad. La API devuelve sus datos y su `version`.
2. Cambia el estado, el responsable o la fecha objetivo y añade un comentario o una evidencia.
3. El cliente envía `PATCH` con los cambios y la `version` que tenía.
4. La API comprueba el rol y que la `version` sigue siendo la misma.
5. Comprueba que el caso no está CERRADA y que el cambio de estado está permitido.
6. Si el nuevo estado es RESUELTA, comprueba que hay evidencia.
7. Guarda el caso y el evento del historial en la misma transacción.
8. Responde `200` con el detalle actualizado y la nueva `version`.

### Flujos alternativos

| Punto | Situación | Respuesta |
|---|---|---|
| 4 | El usuario es VIEWER | `403` |
| 4 | La vulnerabilidad no existe | `404` |
| 4 | Otro usuario ha guardado antes (la `version` ya no coincide) | `409` "Otro usuario ha modificado el registro, vuelve a cargarlo" |
| 5 | El caso está CERRADA | `400` |
| 5 | Transición no permitida (por ejemplo, ABIERTA → CERRADA) | `400` "No se puede pasar de ABIERTA a CERRADA" |
| 6 | Pasa a RESUELTA sin evidencia | `400` |
| 7 | La petición no cambia nada | `400` "No hay ningún cambio que guardar" |
| 7 | Dos guardados llegan a la vez | El segundo `UPDATE ... WHERE version = ?` no encuentra la fila: rollback y `409` |

### Diagrama de flujo

```mermaid
flowchart TD
    A([ANALYST abre el detalle<br/>y recibe la version]) --> B[PATCH /api/vulnerabilities/id/status<br/>cambios + version]
    B --> C{¿Rol ADMIN<br/>o ANALYST?}
    C -- No --> E403[403 Forbidden]
    C -- Sí --> D{¿Existe la<br/>vulnerabilidad?}
    D -- No --> E404[404 Not Found]
    D -- Sí --> V{¿version igual<br/>a la de la BD?}
    V -- No --> E409[409 Conflict<br/>vuelve a cargarlo]
    V -- Sí --> F{¿Está CERRADA?}
    F -- Sí --> E400a[400 ya no se puede modificar]
    F -- No --> G{¿Transición<br/>permitida?}
    G -- No --> E400b[400 No se puede pasar de X a Y]
    G -- Sí --> H{¿Pasa a RESUELTA<br/>sin evidencia?}
    H -- Sí --> E400c[400 falta la evidencia]
    H -- No --> I{¿Hay algún cambio?}
    I -- No --> E400d[400 No hay ningún cambio]
    I -- Sí --> J[Transacción: guardar caso<br/>+ evento en el historial]
    J --> K{¿UPDATE ... WHERE version = ?<br/>encuentra la fila?}
    K -- No --> R[Rollback] --> E409
    K -- Sí --> L([200 OK<br/>detalle con la nueva version])
```

## CU-02b. Nueva valoración CVSS

| Campo | Descripción |
|---|---|
| Actor | ANALYST o ADMIN |
| Endpoint | `POST /api/vulnerabilities/{id}/assessments` |
| Precondiciones | El usuario ha iniciado sesión. La vulnerabilidad existe y no está CERRADA. |
| Postcondiciones | Se añade una valoración al historial con el evaluador (sacado del token) y la fecha. Las anteriores se conservan. |

### Flujo principal

1. El analista calcula el vector con la calculadora oficial de FIRST.
2. El cliente envía la versión, el vector y la nota Base.
3. La API comprueba el rol y que el caso existe y no está CERRADA.
4. El validador comprueba que la versión es 3.1, que el vector empieza por `CVSS:3.1/`, que tiene las ocho
   métricas Base sin repetir y que la nota declarada coincide con la que sale del vector.
5. Se guarda la nueva valoración y la API responde `201`.

### Flujos alternativos

| Punto | Situación | Respuesta |
|---|---|---|
| 3 | El usuario es VIEWER | `403` |
| 3 | La vulnerabilidad no existe | `404` |
| 3 | El caso está CERRADA | `400` |
| 4 | Versión distinta de 3.1, o versión 3.1 con un vector `CVSS:4.0/...` | `400` "Prefijo del vector incompatible" |
| 4 | Falta una métrica, está repetida o tiene un valor inventado | `400` con la métrica que falla |
| 4 | La nota no coincide con el vector (por ejemplo, 4,3 con un vector de 9,8) | `400` "La nota Base declarada no coincide con el vector" |

### Diagrama de flujo

```mermaid
flowchart TD
    A([ANALYST envía versión,<br/>vector y nota]) --> B{¿Rol ADMIN<br/>o ANALYST?}
    B -- No --> E403[403 Forbidden]
    B -- Sí --> C{¿Existe y no<br/>está CERRADA?}
    C -- No existe --> E404[404 Not Found]
    C -- CERRADA --> E400a[400 no se puede valorar]
    C -- Sí --> D{¿Versión 3.1 y vector<br/>empieza por CVSS:3.1/?}
    D -- No --> E400b[400 versión o prefijo incompatible]
    D -- Sí --> F{¿Ocho métricas Base<br/>válidas y sin repetir?}
    F -- No --> E400c[400 métrica que falla]
    F -- Sí --> G{¿La nota declarada coincide<br/>con la calculada?}
    G -- No --> E400d[400 la nota no coincide]
    G -- Sí --> H[Guardar valoración<br/>en el historial]
    H --> I([201 Created])
```
