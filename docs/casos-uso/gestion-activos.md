# CU-03. Gestión de activos

| Campo | Descripción |
|---|---|
| Actores | ADMIN, ANALYST o VIEWER para consultar. ADMIN o ANALYST para dar de alta. |
| Endpoints | `GET /api/assets` y `POST /api/assets`. |
| Precondiciones | El usuario ha iniciado sesión y envía un JWT válido. Para el alta, el código debe estar libre y el propietario y el proveedor indicados deben existir. |
| Postcondiciones | La consulta devuelve los activos que coinciden. El alta guarda un activo con propietario y, si se indicó, proveedor TIC. |

## Flujo principal

### Consulta

1. El usuario abre el catálogo y el cliente envía `GET /api/assets`. Puede combinar los filtros opcionales `type`, `environment`, `active` y `providerCode`.
2. La API lee los activos en orden ascendente de código y aplica los filtros en el controlador. `type` y `environment` se comparan sin distinguir mayúsculas. `providerCode` coincide exactamente y `active` admite `true` o `false`.
3. La API responde `200` con la lista de fichas. Por ejemplo, `GET /api/assets?type=API&environment=PRODUCCION&active=true&providerCode=PRV-NUBE` devuelve los activos que cumplen los cuatro filtros.

### Alta

1. Un ADMIN o ANALYST envía `POST /api/assets` con `code`, `name`, `type` y `environment`. Los cuatro campos son obligatorios y no pueden estar en blanco. `code` admite hasta 40 caracteres.
2. La API comprueba que el código esté libre. Si `ownerEmail` se omite o está en blanco, asigna como propietario al usuario autenticado. Si `providerCode` se omite o está en blanco, guarda el activo sin proveedor. Si `active` se omite, usa `true`.
3. La API guarda el activo en una transacción y responde `201` con la ficha creada y la cabecera `Location: /api/assets/{code}`.

## Flujos alternativos

| Punto | Situación | Respuesta |
|---|---|---|
| Consulta 1 / Alta 1 | Falta un JWT válido | `401` |
| Consulta 1 | El valor de `active` no se puede convertir a booleano | `400` |
| Consulta 3 | Ningún activo cumple los filtros | `200` con `[]` |
| Alta 1 | El usuario es VIEWER | `403` |
| Alta 1 | Falta un campo obligatorio, está en blanco o el código supera 40 caracteres | `400` con los campos que fallan |
| Alta 2 | El propietario o el proveedor indicado no existe | `400` con el correo o el código que no se encuentra |
| Alta 2 / Alta 3 | El código ya existe o una inserción simultánea provoca un conflicto | `409` |

## Diagrama de flujo

```mermaid
flowchart TD
    A([Usuario abre el catálogo]) --> B{¿JWT válido?}
    B -- No --> E401["401 Unauthorized"]
    B -- Sí --> C{¿Consultar o dar de alta?}
    C -- Consultar --> D["GET /api/assets<br/>Filtros opcionales"]
    D --> V{¿Filtros válidos?}
    V -- No --> E400["400 Bad Request"]
    V -- Sí --> H["Aplicar filtros<br/>Conservar orden por código"]
    H --> I(["200 OK · Lista de activos"])
    C -- Alta --> J{¿ADMIN o ANALYST?}
    J -- No --> E403["403 Forbidden"]
    J -- Sí --> K["POST /api/assets"]
    K --> L{¿Campos obligatorios válidos?}
    L -- No --> E400
    L -- Sí --> M{¿Código libre?}
    M -- No --> E409["409 Conflict"]
    M -- Sí --> N["Resolver propietario y proveedor<br/>Aplicar valores por defecto"]
    N --> O{¿Referencias válidas?}
    O -- No --> E400
    O -- Sí --> P["Guardar activo en una transacción"]
    P -- Conflicto al guardar --> E409
    P -- Guardado --> Q(["201 Created · Ficha y Location"])
```
