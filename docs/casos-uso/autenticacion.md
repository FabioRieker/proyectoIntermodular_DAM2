# CU-01. Autenticación

| Campo | Descripción |
|---|---|
| Actor | ADMIN, ANALYST o VIEWER |
| Endpoint | `POST /api/auth/login` |
| Precondiciones | El usuario existe en la tabla `users`, está activo y tiene un rol. La API está arrancada (por HTTPS en el perfil `ssl`). |
| Postcondiciones | El cliente tiene un token JWT válido durante 24 h y sabe el rol del usuario para mostrar sus opciones. |

## Flujo principal

1. El usuario escribe su email y su contraseña en el cliente.
2. El cliente envía `POST /api/auth/login` con `{ "email": ..., "password": ... }`.
3. La API valida el formato (email y contraseña obligatorios).
4. Spring Security busca el usuario y compara la contraseña con el hash BCrypt.
5. La API genera un token JWT con el email, el rol y la caducidad.
6. La API responde `200` con `{ "token", "role", "expiresIn" }`.
7. El cliente guarda el token y lo envía en cada petición: `Authorization: Bearer <token>`.

## Flujos alternativos

| Punto | Situación | Respuesta |
|---|---|---|
| 3 | Falta el email o la contraseña | `400` con el campo que falla |
| 4 | El email no existe o la contraseña no coincide | `401` "Credenciales inválidas" (el mismo mensaje en los dos casos) |
| 4 | La cuenta está desactivada | `401` |
| 7 | Más tarde, el token caduca o está manipulado | `401` en la petición que lo use: el cliente vuelve al login |
| 7 | El rol no tiene permiso para una operación | `403` (ver la tabla de `docs/psp/seguridad.md`) |

## Diagrama de flujo

```mermaid
flowchart TD
    A([Usuario escribe email y contraseña]) --> B[POST /api/auth/login]
    B --> C{¿Email y contraseña<br/>con formato válido?}
    C -- No --> E400[400 Bad Request<br/>campo que falla]
    C -- Sí --> D{¿Existe el usuario<br/>y está activo?}
    D -- No --> E401[401 Credenciales inválidas]
    D -- Sí --> F{¿BCrypt: la contraseña<br/>coincide con el hash?}
    F -- No --> E401
    F -- Sí --> G[Generar JWT<br/>email + rol + caducidad]
    G --> H[200 OK<br/>token, role, expiresIn]
    H --> I([El cliente guarda el token])

    I --> J[Petición protegida<br/>Authorization: Bearer token]
    J --> K{¿Firma y caducidad<br/>correctas?}
    K -- No --> E401b[401 Unauthorized]
    K -- Sí --> L{¿El rol tiene permiso?<br/>@PreAuthorize}
    L -- No --> E403[403 Forbidden]
    L -- Sí --> M([Se ejecuta la operación])
```
