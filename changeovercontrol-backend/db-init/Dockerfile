FROM mcr.microsoft.com/mssql/server:2022-latest

USER root

ENV ACCEPT_EULA=Y

ENV PATH="$PATH:/opt/mssql-tools18/bin"

COPY . /usr/src/app/db-init

RUN chmod +x /usr/src/app/db-init/run-initialization.sh

USER mssql