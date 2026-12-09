# Planificación y seguimiento

Las fechas reales salen del historial de pull requests de GitHub.

## Roles

| Integrante | Responsabilidad |
|---|---|
| Fabio Rieker (líder) | DevSecOps, seguridad, concurrencia y procesos (PSP), Digitalización, coordinación |
| Ricardo Crespo | Base de datos (AD), proveedores TIC (SGE), Sostenibilidad |
| Guillermo Torres | Web y Android (DI, PMDM), Inglés, modelo de negocio (IPE II) |

## Plan inicial

```mermaid
gantt
    dateFormat YYYY-MM-DD
    axisFormat %d/%m
    section Fabio
    GitHub, CI y Docker           :2026-10-23, 2026-11-01
    Login JWT y roles             :2026-11-01, 2026-11-09
    Concurrencia                  :2026-11-09, 2026-11-16
    Escáner e informes            :2026-11-16, 2026-11-23
    Despliegue y Digitalización   :2026-11-23, 2026-12-01
    section Ricardo
    Modelo de datos y JSON        :2026-10-23, 2026-11-01
    Entidades e importador        :2026-11-01, 2026-11-09
    Vulnerabilidades y CVSS       :2026-11-09, 2026-11-16
    Proveedores TIC y BPMN        :2026-11-16, 2026-11-23
    Sostenibilidad                :2026-11-23, 2026-12-01
    section Guillermo
    Wireframes y proyecto base    :2026-10-23, 2026-11-01
    Login y activos               :2026-11-01, 2026-11-09
    Vulnerabilidades y estados    :2026-11-09, 2026-11-16
    Dashboard y Android           :2026-11-16, 2026-11-23
    Inglés y negocio              :2026-11-23, 2026-12-01
```

## Lo que pasó de verdad

| Integrado | Entrega | Pull request | Autor | Previsto |
|---|---|---|---|---|
| 24 oct | Repositorio, CI y Docker base | #1 a #4 | Fabio | 31 oct |
| 19 nov | Esqueleto del backend y mejora del CI | #5, #6 | Fabio | 8 nov |
| 28 nov | Login JWT con 3 roles | #7, #9 | Fabio | 8 nov |
| 28 nov | Modelo de datos, importador, CVSS y filtros | #8 | Ricardo | 15 nov |
| 28 nov | Flyway, escáner, CORS, API REST e imagen Docker | #10 a #15 | Fabio | 22 nov |
| 7 dic | Cliente web: login, vulnerabilidades, activos, proveedores y auditoría | #16 | Guillermo | 15 nov |
| 7 dic | README, glosario y executive summary en inglés | #17 | Guillermo | 30 nov |

## Desviaciones

- El objetivo de tener todo el código el 30 de noviembre no se cumplió.
- Entre el 24 de octubre y el 19 de noviembre no se integró nada.
- La mayor parte del backend se integró el mismo día (28 de noviembre). Varias entregas dependían unas de otras.
- Los pull requests #16 y #17 se abrieron el 29 de noviembre contra `main` en vez de `develop`. Se corrigió la
  rama de destino antes de integrarlos.

## Contribuciones individuales

El detalle se puede consultar en GitHub, en *Insights → Contributors* y en la lista de pull requests cerrados.
