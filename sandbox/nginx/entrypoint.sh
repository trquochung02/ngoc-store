#!/bin/sh
set -eu

CERT_DIR="/etc/nginx/certs"
CERT_FILE="${CERT_DIR}/sandbox.crt"
KEY_FILE="${CERT_DIR}/sandbox.key"

mkdir -p "${CERT_DIR}"

if [ ! -f "${CERT_FILE}" ] || [ ! -f "${KEY_FILE}" ]; then
  echo "[Sandbox Nginx] Generating self-signed TLS certificate for localhost & 127.0.0.1..."
  openssl req -x509 -nodes -days 365 -newkey rsa:2048 \
    -keyout "${KEY_FILE}" \
    -out "${CERT_FILE}" \
    -subj "/C=VN/ST=Hanoi/L=Hanoi/O=Bao Cac Ngoc Quy Sandbox/CN=localhost" \
    -addext "subjectAltName=DNS:localhost,IP:127.0.0.1"
fi

echo "[Sandbox Nginx] Validating Nginx configuration..."
nginx -t

echo "[Sandbox Nginx] Starting Reverse Proxy Gateway (HTTP :80 & HTTPS :443)..."
exec nginx -g "daemon off;"
