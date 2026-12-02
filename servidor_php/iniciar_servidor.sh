#!/bin/sh
# Servidor Olfy com SQLite (sem MySQL). Uso: STRIPE_SECRET=sk_test_... ./iniciar_servidor.sh
cd "$(dirname "$0")"
export OLFY_DB_DSN="sqlite:auto" OLFY_BASE_URL="http://10.0.2.2:8000" RASTREIO_PROVIDER="${RASTREIO_PROVIDER:-demo}"
echo "Servidor Olfy em http://localhost:8000  (emulador: http://10.0.2.2:8000)"
exec php -S 127.0.0.1:8000
