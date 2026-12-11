# 3.2. Consulta de vulnerabilidades con filtros y paginación

Quiero listar los casos abiertos de `AST-PAGOS` cuya valoración vigente tenga severidad crítica. La consulta del proyecto está en [VulnerabilityRepository.findSummaries](../../backend/src/main/java/com/vulnfollowup/repository/VulnerabilityRepository.java).

## Valoración vigente y filtro por activo

1. Para cada caso, `LEFT JOIN LATERAL` consulta sus valoraciones y ordena por `assessed_at DESC, id DESC`. Con `LIMIT 1` se queda con la más reciente. Si dos valoraciones tienen la misma fecha y hora, gana la de ID mayor.
2. Después se aplican los filtros `ABIERTA` y `CRITICA`. Si un caso tenía un 9.8 y su valoración vigente es 5.3, queda fuera. Los casos sin valoración se pueden listar sin filtros CVSS. En este ejemplo quedan fuera porque su severidad es `NULL`.
3. `EXISTS` comprueba si el caso tiene un enlace a `AST-PAGOS` a través de `vulnerability_assets`. Si el mismo caso también afecta a `AST-PORTAL`, sigue ocupando una sola fila.

## Página y total

La página se ordena por puntuación descendente, con los valores nulos al final. Si dos casos tienen la misma puntuación, se ordenan por ID de caso ascendente. Java empieza a numerar las páginas en cero. Con un tamaño de 10, la primera página usa `OFFSET 0` y la segunda, `OFFSET 10`.

El repositorio define un `countQuery` con los mismos filtros y sin paginación. Así, si hay 23 coincidencias, la primera página muestra 10 fichas y el total sigue siendo 23.

## Ejemplo para ejecutar en PostgreSQL

Fijo `status = 'ABIERTA'`, `severity = 'CRITICA'` y `assetCode = 'AST-PAGOS'`. Dejo `assigneeId`, `minScore` y `maxScore` sin filtrar. Uso la página 0 con tamaño 10. En esta versión manual, la página y el total se devuelven juntos. Si la página está vacía, queda una fila con el total y los datos del caso a `NULL`.

```sql
WITH coincidencias AS (
    SELECT v.id, v.identifier, v.title, v.status, v.assignee_id,
           vigente.base_score, vigente.severity
    FROM vulnerabilities v
    LEFT JOIN LATERAL (
        SELECT c.base_score, c.severity
        FROM cvss_assessments c
        WHERE c.vulnerability_id = v.id
        ORDER BY c.assessed_at DESC, c.id DESC
        LIMIT 1
    ) vigente ON true
    WHERE v.status = 'ABIERTA'
      AND vigente.severity = 'CRITICA'
      AND EXISTS (
          SELECT 1
          FROM vulnerability_assets va
          JOIN assets a ON a.id = va.asset_id
          WHERE va.vulnerability_id = v.id AND a.code = 'AST-PAGOS'
      )
), pagina AS (
    SELECT *
    FROM coincidencias
    ORDER BY base_score DESC NULLS LAST, id ASC
    LIMIT 10 OFFSET 0
)
SELECT pagina.*, total.casos AS total
FROM (SELECT count(*) AS casos FROM coincidencias) total
LEFT JOIN pagina ON true
ORDER BY pagina.base_score DESC NULLS LAST, pagina.id ASC;
```

En una base de pruebas con PostgreSQL 18.7, el caso sintético `VFU-AD-001` salió una vez, con nota `9.8` y total `1`, aunque estaba enlazado a `AST-PAGOS` y `AST-PORTAL`. Quedaron fuera los casos de control con una valoración crítica antigua, con estado cerrado y con otro activo.
