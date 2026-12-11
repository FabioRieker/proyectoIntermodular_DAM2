# Evidencia de importación en PostgreSQL

La prueba del 10 de diciembre de 2026 usó PostgreSQL 18.7 y la API de `tarea/docs-ad-hito`. Flyway creó el esquema y cargó los usuarios de desarrollo en una base separada. Se cargaron `data/providers.json` y `data/assets.json`, después `data/vulnerabilities.json` y por último `data/vulnerabilities-invalid.json`. Se guardaron los cuerpos de respuesta y los resultados de PostgreSQL sin datos de autenticación.

Los archivos `01-carga.txt` y `02-fallo.txt` conservan la salida de la ejecución. `03-postgresql.txt` conserva la consulta posterior al fallo y `04-casos-conservados.txt` compara los 20 identificadores antes y después.

## Capturas

- [Importación desde la API](importacion-api.png). La terminal muestra las respuestas guardadas, con HTTP 200 y 20 casos importados, y HTTP 400 en el registro 2.
- [Comprobación del rollback en PostgreSQL](rollback-postgresql.png). La consulta en directo muestra 20 casos de demostración y cero casos, enlaces y valoraciones para los dos identificadores del lote defectuoso.

## Comandos utilizados

Desde la raíz del repositorio, este comando muestra las salidas que aparecen en la captura de la API:

```bash
cat docs/ad/evidencias/01-carga.txt docs/ad/evidencias/02-fallo.txt
```

La captura de PostgreSQL se tomó con este comando en la instancia temporal:

```bash
psql -h /tmp/vfu-ad-memoria.cbFGRU -p 52619 -U postgres -d vfu_ad_hito \
  -X -v ON_ERROR_STOP=1 -f docs/ad/evidencias/comprobar-rollback.sql
```

La salida de la consulta se puede volver a abrir con `cat docs/ad/evidencias/03-postgresql.txt`.
