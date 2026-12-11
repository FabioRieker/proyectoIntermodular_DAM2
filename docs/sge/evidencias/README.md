# Evidencia del informe por proveedor

| Fichero | Contenido |
| :--- | :--- |
| [informe-proveedores-maven.txt](informe-proveedores-maven.txt) | Cinco líneas del log de Maven del 10 de diciembre de 2026: base PostgreSQL 18.7, las cuatro pruebas de `ProviderReportTest` y las 113 de la suite con `BUILD SUCCESS`. El log completo no se versiona. |
| [informe-prv-nube.txt](informe-prv-nube.txt) | Salida real de `GET /api/providers/PRV-NUBE/report` con la cuenta VIEWER: `HTTP 200` y una vista filtrada con `jq` (código, `atRisk`, número de casos y la ficha `VFU-IMP-0001`). |
| [informe-prv-nube-respuesta.json](informe-prv-nube-respuesta.json) | Respuesta completa de esa misma petición, sin filtrar. |

Ninguno de los ficheros contiene credenciales ni tokens.

## Cómo se obtuvo la salida HTTP

El 10 de diciembre de 2026 se ejecutó el backend de la rama `tarea/sge-informe-proveedores` (commit `3f71fcf`) en una copia temporal, contra una base PostgreSQL 18.7 aislada y vacía. Flyway creó el esquema y los usuarios de desarrollo, y `api/cargar-datos.sh` cargó el catálogo y los 20 casos de `data/`.

La respuesta fue `HTTP 200`, con `atRisk: true` y 12 casos pendientes. `VFU-IMP-0001` afecta a `AST-PAGOS` y `AST-PORTAL`, los dos activos de `PRV-NUBE`, y aparece una sola vez. Los datos de demostración no traen fecha objetivo, así que `dueDate` llega a `null` en todos los casos. La fecha se comprueba en `ProviderReportTest`, que fija `2026-12-31` y la recibe en la respuesta.

## Mostrar la salida para una captura

Desde la raíz del repositorio:

```bash
cat docs/sge/evidencias/informe-prv-nube.txt
```

La captura debe mostrar el `HTTP 200`, `PRV-NUBE`, `atRisk: true` y la ficha `VFU-IMP-0001`.

## Repetir la consulta

Hace falta una copia de trabajo con el informe, es decir, con la rama `tarea/sge-informe-proveedores` o con `develop` cuando esté integrada. Usa una base local vacía, separada de la de trabajo.

1. En una terminal, desde la raíz de esa copia, arranca el backend apuntando a la base vacía:

   ```bash
   (cd backend && DB_URL=jdbc:postgresql://localhost:5432/<base_vacia> bash ./mvnw spring-boot:run)
   ```

2. En otra terminal, también en la raíz, carga los datos de demostración una vez:

   ```bash
   sh api/cargar-datos.sh http://localhost:8080
   ```

3. En esa segunda terminal, con `curl` y `jq`, pide el informe como VIEWER. La contraseña de la cuenta de demostración no se muestra al escribirla y el token solo se usa como cabecera:

   ```bash
   url=http://localhost:8080
   read -rsp 'Contraseña de la cuenta VIEWER de demostración: ' viewer_password
   printf '\n'
   token=$(jq -nc --arg email 'viewer@vulnfollowup.local' \
     --arg password "$viewer_password" '{email:$email,password:$password}' |
     curl -fsS "$url/api/auth/login" -H 'Content-Type: application/json' --data-binary @- |
     jq -er '.token')
   unset viewer_password
   curl -sS -o docs/sge/evidencias/informe-prv-nube-respuesta.json -w 'HTTP %{http_code}\n' \
     -H "Authorization: Bearer $token" "$url/api/providers/PRV-NUBE/report"
   unset token
   jq '{providerCode, atRisk, pendientes: (.pending | length),
        pending: [.pending[] | select(.identifier == "VFU-IMP-0001")]}' \
     docs/sge/evidencias/informe-prv-nube-respuesta.json
   ```

La petición sobrescribe `informe-prv-nube-respuesta.json`. El `id` de la valoración y `assessedAt` dependen de cada carga, así que esos dos valores pueden cambiar.
