#!/bin/bash
# Script manual para rebuild da imagem base do banco de dados.
# Normalmente executado automaticamente pela pipeline quando db-init/Dockerfile ou run-initialization.sh mudam.
# Use este script apenas para rebuild pontual ou para popular o GitLab Registry pela primeira vez.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [ -z "$CI_REGISTRY_IMAGE" ]; then
    if [ -f "$SCRIPT_DIR/../.env" ]; then
        set -o allexport
        source "$SCRIPT_DIR/../.env"
        set +o allexport
    fi
fi

echo "--------------------------------------------------"
echo "Build Manual da Imagem Base — Database"
echo "--------------------------------------------------"

if [ -z "$CI_REGISTRY_IMAGE" ]; then
    echo "ERRO: Variável CI_REGISTRY_IMAGE não definida."
    echo "   Adicione CI_REGISTRY_IMAGE=registry.gitlab.com/grupo/projeto no arquivo .env"
    echo "   ou execute: export CI_REGISTRY_IMAGE=registry.gitlab.com/grupo/projeto"
    exit 1
fi

FULL_IMAGE="$CI_REGISTRY_IMAGE/$DB_IMAGE_NAME"

echo "Alvo: $FULL_IMAGE:latest"
echo "--------------------------------------------------"

echo "Autenticando no GitLab Registry..."
docker login registry.gitlab.com

echo "Construindo imagem base..."
docker build -f Dockerfile -t "$FULL_IMAGE:latest" .

echo "Enviando para o GitLab Registry..."
docker push "$FULL_IMAGE:latest"

echo "--------------------------------------------------"
echo "SUCESSO! $FULL_IMAGE:latest atualizado."
echo "--------------------------------------------------"