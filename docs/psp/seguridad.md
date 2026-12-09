# Seguridad: HTTPS, login y roles

## 1. HTTPS (SSL)

La API funciona por HTTPS con el perfil `ssl` de Spring. El certificado es autofirmado y se crea con
`keytool`, que viene con el JDK. No se sube al repositorio (`backend/certs/` está en el `.gitignore`).

| Pieza | Valor |
|---|---|
| Herramienta | `keytool` (JDK 21) |
| Fichero | `backend/certs/vulnfollowup.p12` (PKCS12, RSA 2048, 365 días) |
| Nombre y SAN | `CN=localhost`, `SAN=dns:localhost,ip:127.0.0.1` |
| Puerto | `8443` (se cambia con `SSL_PORT`) |
| Contraseña del almacén | Variable de entorno `SSL_KEYSTORE_PASSWORD`, nunca en el repositorio |

```bash
cd backend
SSL_KEYSTORE_PASSWORD=tu_clave sh generar-certificado.sh
SPRING_PROFILES_ACTIVE=ssl SSL_KEYSTORE_PASSWORD=tu_clave ./mvnw spring-boot:run
curl -k https://localhost:8443/api/health
```

En `docker compose` el backend sigue en HTTP dentro de la red interna de Docker, porque solo le habla el
contenedor de la web (nginx).

## 2. Login y token JWT

1. El cliente envía email y contraseña a `POST /api/auth/login`.
2. Spring Security busca el usuario en la tabla `users` y compara la contraseña con el hash **BCrypt**
   (con salt). La contraseña nunca se guarda en texto plano.
3. Si es correcta, se devuelve un token JWT firmado con HMAC. Dentro van el email, el rol y la caducidad
   (24 h por defecto, `JWT_EXPIRATION_SECONDS`).
4. En cada petición, `JwtAuthenticationFilter` lee la cabecera `Authorization: Bearer <token>`, comprueba la
   firma y la caducidad y deja al usuario autenticado con su rol.
5. La API no guarda sesiones (`STATELESS`), así que CSRF está desactivado: no hay cookies que robar.

Si falla el email o la contraseña, el mensaje es el mismo ("Credenciales inválidas"), para no revelar qué
emails existen.

## 3. Permisos por rol (RBAC)

Los roles se comprueban **en el servidor** con `@PreAuthorize` en cada controlador. Aunque un cliente
enseñe un botón por error, la API rechaza la petición.

| Endpoint | VIEWER | ANALYST | ADMIN |
|---|:---:|:---:|:---:|
| `POST /api/auth/login`, `GET /api/health` | público | público | público |
| `GET /api/assets`, `GET /api/providers` | ✅ | ✅ | ✅ |
| `GET /api/vulnerabilities`, `GET /api/vulnerabilities/{id}` y su historial | ✅ | ✅ | ✅ |
| `GET /api/dashboard/summary`, consultar informes y análisis | ✅ | ✅ | ✅ |
| `POST /api/assets` | ❌ 403 | ✅ | ✅ |
| `POST /api/vulnerabilities` y `POST /api/vulnerabilities/import` | ❌ 403 | ✅ | ✅ |
| `PATCH /api/vulnerabilities/{id}/status` (remediación) | ❌ 403 | ✅ | ✅ |
| `POST /api/vulnerabilities/{id}/assessments` (nueva valoración CVSS) | ❌ 403 | ✅ | ✅ |
| `POST /api/reports`, `POST /api/scans` | ❌ 403 | ✅ | ✅ |
| `POST /api/providers`, `DELETE /api/providers/{code}` | ❌ 403 | ❌ 403 | ✅ |
| `POST /api/catalog/import` (carga de activos y proveedores) | ❌ 403 | ❌ 403 | ✅ |

## 4. Respuestas de error

Todos los errores de seguridad devuelven JSON con el mismo formato:

| Situación | Código | Quién responde |
|---|---|---|
| Sin token, token caducado o firma incorrecta | `401` | `JwtAuthenticationEntryPoint` |
| Email o contraseña incorrectos | `401` | `AuthController` |
| Token válido pero rol sin permiso | `403` | `JwtAccessDeniedHandler` |

## 5. Cómo se prueba

- **JUnit:** `SecurityTest`, `AuthControllerTest` y los tests de cada controlador comprueban los `401` y `403`.
- **Postman:** la colección de `backend/tests/` hace login con los tres roles y comprueba que un VIEWER no
  puede escribir y que un ANALYST no puede gestionar proveedores.
