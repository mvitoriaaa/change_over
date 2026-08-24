# Arquivo: Dockerfile.base
# Objetivo: Ter o Java, o Maven e as dependências pesadas já baixadas.
 
FROM maven:3.9.9-eclipse-temurin-21
 
WORKDIR /app
 
# Copia apenas o arquivo de receitas
COPY pom.xml .
 
# Baixa as dependências + Plugins para ficar salvo na imagem
RUN mvn dependency:go-offline