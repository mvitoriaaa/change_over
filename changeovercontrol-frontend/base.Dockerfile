# node:22-alpine, pinado em 2026-07-29 (evita que um --pull traga uma versão nova
# inesperada e quebre o build silenciosamente; para atualizar, gere um novo digest com
# `docker buildx imagetools inspect node:22-alpine` e atualize este comentário também).
FROM node:22-alpine@sha256:c610fcdfb1d5b4740dd70c284ed3cb16bb857e0f7166196e36a5501df7a3aa32

WORKDIR /app

# Mantém sincronizado com devDependencies["@angular/cli"] no package.json
RUN npm install -g @angular/cli@20.1.6

# Copy package files
COPY package*.json ./

RUN if [ -f package-lock.json ]; then npm ci; else npm install; fi
