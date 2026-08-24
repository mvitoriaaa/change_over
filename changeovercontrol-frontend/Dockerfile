ARG REGISTRY
ARG IMAGE_NAME

# =================================================================
# ESTÁGIO 1: BUILD (com Node.js)
# =================================================================
FROM ${REGISTRY}/${IMAGE_NAME}:latest AS build

WORKDIR /app

# Copy source code
COPY . .

# Build the application
RUN npm run build --configuration=production

# =================================================================
# ESTÁGIO 2: PRODUCTION (com Nginx)
# =================================================================
# nginx:alpine (1.31.3-alpine), pinado em 2026-07-15 (evita que um --pull traga uma versão
# nova inesperada e quebre o build silenciosamente; para atualizar, gere um novo digest com
# `docker buildx imagetools inspect nginx:alpine` e atualize este comentário também).
FROM nginx:alpine@sha256:4a73073bd557c65b759505da037898b61f1be6cbcc3c2c3aeac22d2a470c1752 AS production

# ANTES de copiar, apague os arquivos padrão do Nginx
RUN rm -rf /usr/share/nginx/html/*

# Copy built application
COPY --from=build /app/dist/change-over-control/* /usr/share/nginx/html/

RUN mkdir -p /templates /etc/nginx/templates

# Copia todos os arquivos de template para a pasta /templates/ do container
COPY nginx*.conf.template /templates/

# Healthcheck real: confirma que o nginx está servindo, não só que o processo existe
# (ciente do NGINX_TEMPLATE, ver healthcheck.sh)
COPY healthcheck.sh /usr/local/bin/healthcheck.sh
RUN chmod +x /usr/local/bin/healthcheck.sh

ARG NGINX_TEMPLATE
ENV NGINX_TEMPLATE=${NGINX_TEMPLATE}

# Expose ports
EXPOSE 80
EXPOSE 443

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD /usr/local/bin/healthcheck.sh

# Substitui as variáveis de ambiente e inicia o Nginx
CMD /bin/sh -c "cp /templates/${NGINX_TEMPLATE} /etc/nginx/templates/default.conf.template && envsubst '\${API_PROXY_URL} \${SERVER_NAME} \${SERVER_IP} \${SERVER_HOSTNAME} \${SSL_CERT_PATH} \${SSL_KEY_PATH}' < /etc/nginx/templates/default.conf.template > /etc/nginx/conf.d/default.conf && nginx-debug -g 'daemon off;'"
