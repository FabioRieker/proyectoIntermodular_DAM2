# Stack tecnológico, versiones e infraestructura

Versiones comprobadas en el entorno de desarrollo el 9 de diciembre de 2026.

## Lenguaje y runtime

| Pieza | Versión |
|---|---|
| JDK | OpenJDK 21.0.13 (Java 21 LTS) |
| Gestor de dependencias | Maven 3.9.16, con el wrapper `mvnw` incluido en `backend/` (no hace falta instalar Maven) |

## Framework y librerías del backend

| Pieza | Versión | Para qué |
|---|---|---|
| Spring Boot | 4.1.3 | Base del servidor |
| Spring Web MVC | 7.0.11 (Spring Framework 7) | API REST |
| Spring Security | 7.1.3 | Login, filtro JWT y roles con `@PreAuthorize` |
| Spring Data JPA + Hibernate | Hibernate 7.4.15 | Entidades y repositorios |
| `JdbcTemplate` (Spring JDBC) | (Spring Boot 4.1.3) | Consultas de agregación del dashboard y del informe |
| Jakarta Validation | (Spring Boot 4.1.3) | Validación de los DTO (`@NotBlank`, `@Email`...) |
| JJWT | 0.12.7 | Crear y validar los tokens JWT |
| cvss-calculator | 1.5.1 | Calcular la nota a partir del vector CVSS 3.1 para validarla |
| Flyway | 12.4.0 | Migraciones del esquema |
| Tomcat embebido | 11.0.27 | Servidor HTTP/HTTPS dentro del jar |

## Persistencia y base de datos

| Pieza | Versión |
|---|---|
| Motor | PostgreSQL 16.15 (imagen `postgres:16-alpine`) |
| Driver JDBC | `org.postgresql:postgresql` 42.7.14 |
| Scripts SQL | Flyway: `backend/src/main/resources/db/migration` (esquema) y `db/dev` (usuarios de prueba, solo en desarrollo) |

No se usa XAMPP ni MySQL/MariaDB.

## Infraestructura y despliegue local

| Pieza | Detalle |
|---|---|
| Contenedores | Docker 29.9 y Docker Compose v5.0.1 |
| `docker compose up -d` | Solo la base de datos, para desarrollar desde el IDE |
| `docker compose --profile app up -d --build` | Base de datos + backend + web |
| Puertos | `5432` PostgreSQL · `8080` API por HTTP · `8443` API por HTTPS (perfil `ssl`) · `4200` web |
| Certificado SSL | Autofirmado, creado con `keytool` (JDK 21) mediante `backend/generar-certificado.sh` |
| Configuración | Variables de entorno; plantilla en `.env.example`. Ninguna contraseña real en el repositorio |
| CI | GitHub Actions: compilación, tests con un PostgreSQL de servicio y análisis con Trivy |
| CD | Imágenes Docker del backend y de la web publicadas en GitHub Container Registry |
| Escáner de dependencias | Trivy 0.76.2, lanzado por el backend con `ProcessBuilder` |

## Clientes y pruebas

| Pieza | Versión |
|---|---|
| Cliente web | Angular 20.3 + Ionic 8.8 + TypeScript 5.9 |
| Node.js | 20.19 o superior (la imagen Docker usa Node 22) |
| App Android | Ionic + Capacitor 8.6 (en desarrollo) |
| Postman | App 12.40 · Postman CLI 1.94.0 (también vale Newman) |
| Tests del backend | JUnit 6.0.3 (Jupiter) + Spring Boot Test + Spring Security Test |
