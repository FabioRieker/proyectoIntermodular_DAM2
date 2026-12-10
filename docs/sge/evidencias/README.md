# Evidencia del informe por proveedor

[informe-proveedores-maven.txt](informe-proveedores-maven.txt) conserva cinco líneas del log original de Maven del 10 de diciembre de 2026. Fuente local: `/tmp/vfu-sge.lBPIcz/maven.log`, líneas 277, 305, 310, 351 y 361. La ejecución usó PostgreSQL 18.7 y corresponde al informe de `tarea/sge-informe-proveedores`, commit `3f71fcf`. Se ejecutaron 113 pruebas, incluidas las cuatro de `ProviderReportTest`.

## Captura de una respuesta HTTP real

En una copia de trabajo de `tarea/sge-informe-proveedores`, arranca el backend con una base PostgreSQL local separada, vacía y con las migraciones de desarrollo activas. Desde la raíz de esa copia, ejecuta `sh api/cargar-datos.sh http://127.0.0.1:8080` una vez. Ajusta la URL si arrancaste el backend en otro puerto.

En una terminal Bash con `curl` y `jq`, usa la contraseña de la cuenta de consulta de demostración cuando se te pida. Mientras introduces la contraseña no se muestra en pantalla. El token solo se usa como cabecera de la petición.

```bash
url=http://127.0.0.1:8080
read -rsp 'Contraseña de la cuenta VIEWER de demostración: ' viewer_password
printf '\n'
token=$(jq -nc --arg email 'viewer@vulnfollowup.local' \
  --arg password "$viewer_password" '{email:$email,password:$password}' |
  curl -fsS "$url/api/auth/login" -H 'Content-Type: application/json' --data-binary @- |
  jq -er '.token')
unset viewer_password
curl -sS -o /tmp/vfu-sge-respuesta.json -w 'HTTP %{http_code}\n' \
  -H "Authorization: Bearer $token" "$url/api/providers/PRV-NUBE/report"
jq '{providerCode, atRisk, pending: [.pending[] | select(.identifier == "VFU-IMP-0001")]}' \
  /tmp/vfu-sge-respuesta.json
unset token
```

En la captura deben leerse el HTTP 200, el código `PRV-NUBE`, el indicador y la ficha `VFU-IMP-0001`. El comando `jq` selecciona esa ficha para que el resultado quepa en pantalla. El JSON íntegro de la respuesta queda en `/tmp/vfu-sge-respuesta.json`. En el catálogo de demostración, el caso está ligado a `AST-PAGOS` y `AST-PORTAL`, ambos de `PRV-NUBE`. La prueba de integración documentada en la memoria usa sus propios datos y verifica también una fecha objetivo.
