#!/bin/sh
# Genera un certificado autofirmado para probar la API por HTTPS en local.
# Uso (desde la carpeta backend):  SSL_KEYSTORE_PASSWORD=tu_clave sh generar-certificado.sh
# El fichero certs/vulnfollowup.p12 está en el .gitignore y no se sube al repositorio.

if [ -z "$SSL_KEYSTORE_PASSWORD" ]; then
  echo "Falta la variable SSL_KEYSTORE_PASSWORD (mínimo 6 caracteres)"
  exit 1
fi

mkdir -p certs
if [ -f certs/vulnfollowup.p12 ]; then
  echo "Ya existe certs/vulnfollowup.p12, bórralo si quieres generar otro"
  exit 1
fi

keytool -genkeypair \
  -alias vulnfollowup \
  -keyalg RSA -keysize 2048 \
  -validity 365 \
  -storetype PKCS12 \
  -keystore certs/vulnfollowup.p12 \
  -storepass "$SSL_KEYSTORE_PASSWORD" \
  -dname "CN=localhost, OU=DAM2, O=VulnFollowUp, L=Madrid, C=ES" \
  -ext "SAN=dns:localhost,ip:127.0.0.1"

echo "Certificado creado en certs/vulnfollowup.p12 (válido 365 días)"
