#!/bin/sh
set -e
: "${BACKEND_HOST:?BACKEND_HOST environment variable is required}"
sed "s/\${BACKEND_HOST}/${BACKEND_HOST}/g" /etc/prometheus/prometheus.template.yml > /etc/prometheus/prometheus.yml
exec /bin/prometheus \
  --config.file=/etc/prometheus/prometheus.yml \
  --storage.tsdb.path=/prometheus \
  --web.console.libraries=/usr/share/prometheus/console_libraries \
  --web.console.templates=/usr/share/prometheus/consoles
