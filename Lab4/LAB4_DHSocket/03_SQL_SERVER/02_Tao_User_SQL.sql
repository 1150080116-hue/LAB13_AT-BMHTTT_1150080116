USE master;
GO
IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name=N'lab4_user')
    CREATE LOGIN lab4_user WITH PASSWORD=N'LabUser@2026', CHECK_POLICY=ON;
GO
USE LAB4_DHSocket;
GO
IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name=N'lab4_user')
    CREATE USER lab4_user FOR LOGIN lab4_user;
GO
GRANT SELECT, INSERT ON dbo.EventHistory TO lab4_user;
GO
