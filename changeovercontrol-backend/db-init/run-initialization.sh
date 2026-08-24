#!/bin/bash

# Limpa caracteres invisíveis que podem vir do Windows
DB_NAME_CLEAN=$(echo "$DB_NAME" | tr -d '\r' | tr -d '\n')

# Espera um tempo para o serviço do SQL Server iniciar
echo ""
echo "Aguardando o SQL Server iniciar completamente..."

SQLCMD=/opt/mssql-tools18/bin/sqlcmd

# Loop de espera (Healthcheck manual)
until $SQLCMD -S localhost -U sa -P "$MSSQL_SA_PASSWORD" -C -b -Q "SELECT 1" &> /dev/null
do
  echo "SQL Server ainda iniciando... aguardando 1s"
  sleep 3
done

echo ""
echo "--------------------------------------------------------"
echo "Iniciando setup para o banco: $DB_NAME_CLEAN"
echo "--------------------------------------------------------"

# Executa o script SQL para criar o banco de  dados
echo ""
echo "Executando script de setup do banco de dados $DB_NAME_CLEAN ..."
$SQLCMD -S localhost -U sa -P "$MSSQL_SA_PASSWORD" -C -b -d master -i /usr/src/app/db-init/setup.sql -v DB_NAME="$DB_NAME_CLEAN" || exit 1
echo ""

echo ""
echo "Setup do banco de dados concluído."
  echo ""