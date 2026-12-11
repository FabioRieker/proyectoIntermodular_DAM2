-- Datos de demostración. Ejecutar después de schema.sql en una base local vacía.
-- Las cuentas reutilizan los hashes de R__usuarios_desarrollo.sql.
BEGIN;

INSERT INTO roles(code) VALUES ('ADMIN'), ('ANALYST'), ('VIEWER');

INSERT INTO users (email, password_hash, role) VALUES
    ('admin@vulnfollowup.local', '$2a$10$7tFP8ny.tOlgU1RXR3eMVeHnF7Q4l9CRSl/Hwp5PGmYHCRK7ssj1K', 'ADMIN'),
    ('analyst@vulnfollowup.local', '$2a$10$LRYPyt7a/WoEqbZMOUaqwOvniJdoQ7IMXfO3vOIw2s9EZcVi5mmFy', 'ANALYST'),
    ('viewer@vulnfollowup.local', '$2a$10$XH6p67tS2SIDUeINO4dRt./kA3uZPa.s/nIvbCBkP1nABm1UyYwmC', 'VIEWER');

INSERT INTO providers (code, name, service, criticality, contract_ref, review_date, contact) VALUES
    ('PRV-NUBE', 'Nube de Pruebas', 'Alojamiento de aplicaciones', 'ALTA',
        'DEMO-01', DATE '2028-06-30', 'soporte@nube.example'),
    ('PRV-ARCHIVO', 'Archivo de Pruebas', 'Custodia de copias', 'MEDIA',
        'DEMO-02', DATE '2028-12-15', 'contacto@archivo.example');

INSERT INTO assets (code, name, type, owner_id, environment, active, provider_id) VALUES
    ('AST-PAGOS', 'API de pagos', 'API',
        (SELECT id FROM users WHERE email = 'analyst@vulnfollowup.local'),
        'PRODUCCION', true, (SELECT id FROM providers WHERE code = 'PRV-NUBE')),
    ('AST-PORTAL', 'Portal de clientes', 'APLICACION_WEB',
        (SELECT id FROM users WHERE email = 'analyst@vulnfollowup.local'),
        'PREPRODUCCION', true, (SELECT id FROM providers WHERE code = 'PRV-NUBE')),
    ('AST-COPIAS', 'Almacén de copias', 'ALMACENAMIENTO',
        (SELECT id FROM users WHERE email = 'analyst@vulnfollowup.local'),
        'PRODUCCION', true, (SELECT id FROM providers WHERE code = 'PRV-ARCHIVO')),
    ('AST-INVENTARIO', 'Inventario interno', 'APLICACION',
        (SELECT id FROM users WHERE email = 'analyst@vulnfollowup.local'),
        'PRUEBAS', true, NULL);

INSERT INTO vulnerabilities (identifier, title, description, detected_on)
VALUES ('VFU-SQL-0001', 'Discrepancia en controles de acceso durante la conciliación',
    'Caso sintético para comprobar la carga SQL de una vulnerabilidad con dos activos.', DATE '2026-11-01');

INSERT INTO vulnerability_assets (vulnerability_id, asset_id) VALUES
    ((SELECT id FROM vulnerabilities WHERE identifier = 'VFU-SQL-0001'),
        (SELECT id FROM assets WHERE code = 'AST-PAGOS')),
    ((SELECT id FROM vulnerabilities WHERE identifier = 'VFU-SQL-0001'),
        (SELECT id FROM assets WHERE code = 'AST-PORTAL'));

INSERT INTO cvss_assessments (vulnerability_id, assessor_id, cvss_version, vector, base_score)
VALUES ((SELECT id FROM vulnerabilities WHERE identifier = 'VFU-SQL-0001'),
    (SELECT id FROM users WHERE email = 'analyst@vulnfollowup.local'),
    '3.1', 'CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H', 9.8);

COMMIT;
