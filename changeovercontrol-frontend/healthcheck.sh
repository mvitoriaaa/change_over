#!/bin/sh
# Healthcheck real: confirma que o nginx está servindo, não só que o processo existe.
# A porta 80 existe em todo template (dev/test/staging sem SSL e produção); a 443 só
# existe quando o ambiente roda o template com SSL (NGINX_TEMPLATE=nginx.conf.template).
#
# Usa 127.0.0.1 explícito, não "localhost": dentro da imagem Alpine, "localhost" pode
# resolver para ::1 (IPv6) antes de 127.0.0.1, e os templates nginx só escutam em IPv4
# (listen 80;/listen 443 ssl; sem endereço) — resultado seria "connection refused" com
# o nginx 100% saudável, um falso negativo.
set -e

if [ "$NGINX_TEMPLATE" = "nginx.conf.template" ]; then
  # No template com SSL (ver nginx.conf.template), a porta 80 SEMPRE redireciona pra
  # https — server_name catch-all "_", sem exceção — então checar a 80 aqui não prova
  # nada além de "o redirect existe"; pulamos direto pra 443.
  #
  # Forçar só o header Host não basta: conectar em 127.0.0.1 (IP literal) não manda SNI
  # (clientes TLS não mandam SNI pra IP, por norma), então o nginx fecha o handshake com
  # o certificado do primeiro bloco 443 declarado (o de redirect IP→hostname) — e depois,
  # vendo um Host de um vhost diferente do negociado no TLS, rejeita com 400 (hardening
  # do nginx contra confusão de vhost via SNI≠Host, comportamento real observado aqui).
  #
  # SERVER_NAME é uma lista espaçada (nginx aceita múltiplos nomes num server_name só,
  # ex: "helsinki helsinki.fxnbr.com ... 10.8.162.172") — pega só o primeiro, que é um
  # hostname de verdade (não IP), garantindo que o wget manda SNI. Mapeia esse hostname
  # pra 127.0.0.1 só dentro do container (não mexe em DNS público, idempotente) e conecta
  # por ele — SNI e Host batem os dois, direto no bloco de conteúdo real, sem redirect.
  PRIMARY_NAME="${SERVER_NAME%% *}"
  grep -q "127.0.0.1 ${PRIMARY_NAME}$" /etc/hosts || echo "127.0.0.1 ${PRIMARY_NAME}" >> /etc/hosts
  wget -q -O /dev/null --no-check-certificate "https://${PRIMARY_NAME}/" || exit 1
else
  wget -q -O /dev/null http://127.0.0.1/ || exit 1
fi
