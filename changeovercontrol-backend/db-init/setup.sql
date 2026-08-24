-- =================================================================
-- SCRIPT DE SETUP: CRIAÇÃO DE BANCO + BACKUP + LIMPEZA (RETENÇÃO)
-- =================================================================

-- =================================================================
-- PARTE 1: CRIAÇÃO DO BANCO DE DADOS
-- =================================================================

-- Garante o contexto global para criar bancos
USE master;
GO

-- Cria o banco de dados principal se ele ainda não existir
IF NOT EXISTS (SELECT *
               FROM sys.databases
               WHERE name = '$(DB_NAME)')
    BEGIN
        PRINT 'Criando o banco de dados [$(DB_NAME)]...';
        CREATE DATABASE [$(DB_NAME)];
    END;
GO

PRINT 'Banco de dados verificado/criado.';
GO

-- =================================================================
-- PARTE 2: CONFIGURAÇÃO DO JOB DE BACKUP E LIMPEZA
-- =================================================================

-- IMPORTANTE: Muda para o banco de sistema MSDB, onde ficam os Jobs
USE msdb;
GO

PRINT 'Configurando backup e retenção para: $(DB_NAME)';

-- Se o Job já existe, deleta para recriar com as novas regras de horário
IF EXISTS (SELECT job_id
           FROM msdb.dbo.sysjobs
           WHERE name = N'CHANGE-OVER-CONTROL_$(DB_NAME)')
    BEGIN
        PRINT 'Atualizando regras do job existente...'
        EXEC sp_delete_job @job_name = N'CHANGE-OVER-CONTROL_$(DB_NAME)', @delete_unused_schedule=1
    END
GO

-- Cria o Job
EXEC dbo.sp_add_job
     @job_name = N'CHANGE-OVER-CONTROL_$(DB_NAME)',
     @enabled = 1,
     @description = N'Backup via Docker Setup Script';
GO

-- -----------------------------------------------------------------
-- PASSO 1 DO JOB: GERAR O BACKUP
-- -----------------------------------------------------------------
EXEC dbo.sp_add_jobstep
     @job_name = N'CHANGE-OVER-CONTROL_$(DB_NAME)',
     @step_name = N'ExecutarBackup',
     @subsystem = N'TSQL',
     @command = N'DECLARE @fileName VARCHAR(256)
                 SET @fileName = ''/var/opt/mssql/backup/CHANGE-OVER-CONTROL_$(DB_NAME)_'' + CONVERT(VARCHAR(20), GETDATE(), 112) + ''_'' + REPLACE(CONVERT(VARCHAR(5), GETDATE(), 108), '':'', '''') + ''.bak''

                 BACKUP DATABASE [$(DB_NAME)] TO DISK = @fileName WITH FORMAT, COMPRESSION',
     @on_success_action = 3,
     @retry_attempts = 3,
     @retry_interval = 5;
GO

-- -----------------------------------------------------------------
-- PASSO 2 DO JOB: LIMPEZA (RETENÇÃO 72H)
-- -----------------------------------------------------------------
-- O comando xp_delete_file apaga arquivos .bak mais velhos que a data calculada
EXEC dbo.sp_add_jobstep
     @job_name = N'CHANGE-OVER-CONTROL_$(DB_NAME)',
     @step_name = N'2_Limpeza_Antigos',
     @subsystem = N'TSQL',
     @command = N'DECLARE @DataLimite DATETIME
                 -- Define a data limite como "Agora - 72 horas"
                 SET @DataLimite = DATEADD(hour, -72, GETDATE())

                 -- 0 = Arquivos de Backup, 1 = Reportar (não use), "bak" = extensão
                 EXECUTE master.dbo.xp_delete_file 0, N''/var/opt/mssql/backup/'', N''bak'', @DataLimite, 1',
     @on_success_action = 1;
GO

-- -----------------------------------------------------------------
-- AGENDAMENTO:  A CADA 6 HORAS RODAR O JOB
-- -----------------------------------------------------------------
EXEC dbo.sp_add_jobschedule
     @job_name = N'CHANGE-OVER-CONTROL_$(DB_NAME)',
     @name = N'Schedule_6h',
     @freq_type = 4, -- Diário
     @freq_interval = 1, -- A cada 1 dia
     @freq_subday_type = 8, -- Unidade: Horas
     @freq_subday_interval = 6, -- Valor: 6 (A cada 6 horas)
     @active_start_time = 000000; -- Horário que começa
GO

-- Ativa o Job no servidor local
EXEC dbo.sp_add_jobserver
     @job_name = N'CHANGE-OVER-CONTROL_$(DB_NAME)',
     @server_name = N'(local)';
GO

-- Trava final para garantir que o banco subiu
USE [$(DB_NAME)];
GO

PRINT 'Banco carregado e acessível com sucesso: $(DB_NAME)';
GO

PRINT 'Setup completo: Banco e Backup configurados.';
GO