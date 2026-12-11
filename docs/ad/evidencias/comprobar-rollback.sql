SELECT count(*) AS casos_demo
FROM vulnerabilities
WHERE identifier ~ '^VFU-IMP-[0-9]{4}$';

WITH solicitados(identifier) AS (
    VALUES ('VFU-IMP-ROLLBACK-1'), ('VFU-IMP-ROLLBACK-2')
)
SELECT s.identifier, count(DISTINCT v.id) AS casos,
       count(DISTINCT va.asset_id) AS enlaces,
       count(DISTINCT ca.id) AS valoraciones
FROM solicitados s
LEFT JOIN vulnerabilities v ON v.identifier = s.identifier
LEFT JOIN vulnerability_assets va ON va.vulnerability_id = v.id
LEFT JOIN cvss_assessments ca ON ca.vulnerability_id = v.id
GROUP BY s.identifier
ORDER BY s.identifier;
