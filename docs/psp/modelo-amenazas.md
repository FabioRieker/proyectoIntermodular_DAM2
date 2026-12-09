# Modelo de amenazas

## Qué se protege

- La lista de vulnerabilidades sin resolver: a un atacante le diría por dónde entrar.
- Las cuentas de usuario y sus contraseñas.
- El historial de remediación, que sirve como evidencia ante el cliente.

## Quién podría atacarlo

- Alguien de fuera sin cuenta.
- Un usuario con cuenta que intenta hacer más de lo que permite su rol (por ejemplo, un VIEWER).
- Un fichero o un dato manipulado que entra por un formulario o una importación.

## Amenazas y controles

| Amenaza | Control | Dónde |
|---|---|---|
| Entrar sin cuenta | Todas las rutas piden token JWT menos `/`, `/api/health` y el login | `SecurityConfig` |
| Leer el token o la contraseña en la red | HTTPS con el perfil `ssl` (certificado de `keytool`) | `application-ssl.yml` |
| Falsificar un token | Firma HMAC con clave secreta y caducidad de 24 h | `JwtService` |
| Robar las contraseñas de la base de datos | Se guarda un hash BCrypt con salt | tabla `users` |
| Averiguar qué emails existen | Mismo mensaje si falla el email o la contraseña | `AuthController` |
| Un VIEWER modifica datos | Los roles se comprueban en el servidor con `@PreAuthorize` | controladores |
| Firmar un cambio como otra persona | El autor sale del token, no del cuerpo de la petición | `RemediationService` |
| Inyección SQL | Consultas con parámetros, nunca concatenando datos del usuario | repositorios |
| Inyección de comandos en el escáner | Comando y carpeta fijos en la configuración, sin shell | `TrivyRunner` |
| Código en los informes (XSS, fórmulas de Excel) | Se escapa el HTML y se neutralizan las fórmulas | `ReportMain` |
| Perder cambios simultáneos | Control optimista con `@Version` | `Vulnerability` |
| Librerías vulnerables en nuestro proyecto | Trivy en cada pull request | `ci.yml` |
| Secretos en el repositorio | Variables de entorno; el CI rechaza ficheros `.env` | `application.yml`, `ci.yml` |

## Riesgos que quedan

- **No hay límite de intentos de login.** Se podrían probar contraseñas sin parar. Mejora: bloquear unos minutos
  tras varios fallos.
- **El certificado es autofirmado.** Sirve para cifrar en local, pero el navegador y Postman avisan. En un
  despliegue real se usaría un certificado de una autoridad (por ejemplo, Let's Encrypt).
- **Un token no se puede anular** antes de que caduque. Mejora: duración más corta y token de refresco.
- **`JWT_SECRET` tiene un valor por defecto para desarrollo.** En producción hay que cambiarlo siempre.
- **La web guarda el token en `localStorage`**, que un script malicioso podría leer. Angular escapa los datos que
  muestra, lo que reduce el riesgo.

## Severidad y prioridad no son lo mismo

CVSS mide la gravedad técnica. La prioridad depende también del activo, de si está expuesto y de la fecha
objetivo: un 7,5 en la API de pagos puede ir antes que un 9,8 en un entorno de pruebas.
