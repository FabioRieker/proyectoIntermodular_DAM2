#!/bin/sh
# Carga los datos de ejemplo de data/ (proveedores, activos y 20 vulnerabilidades).
# Uso, con el backend arrancado:  sh api/cargar-datos.sh [url]
set -e
URL=${1:-http://localhost:8080}
DATA="$(dirname "$0")/../data"

# Pide un token: login <email> <contraseña>
login() {
    curl -sf "$URL/api/auth/login" -H "Content-Type: application/json" \
        -d "{\"email\":\"$1\",\"password\":\"$2\"}" | sed 's/.*"token":"\([^"]*\)".*/\1/'
}

ADMIN=$(login admin@vulnfollowup.local 'AdminSec2026!')
if [ -z "$ADMIN" ]; then
    echo "No se pudo iniciar sesión en $URL. ¿Está arrancado el backend?"
    exit 1
fi

echo "Catálogo:"
curl -s "$URL/api/catalog/import" -H "Authorization: Bearer $ADMIN" \
    -F "providers=@$DATA/providers.json" -F "assets=@$DATA/assets.json"
echo
echo "Vulnerabilidades:"
curl -s "$URL/api/vulnerabilities/import" -H "Authorization: Bearer $ADMIN" \
    -F "file=@$DATA/vulnerabilities.json"
echo
