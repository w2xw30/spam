@echo off
REM Creates the sahayog database from scratch and loads demo data.
REM WARNING: deletes the existing sahayog database. Start MySQL in XAMPP first.
cd /d "%~dp0"
set MYSQL=C:\xampp\mysql\bin\mysql.exe
set PHP=C:\xampp\php\php.exe

"%MYSQL%" -u root < schema.sql || goto :error
"%MYSQL%" -u root sahayog < seed_places.sql || goto :error
"%MYSQL%" -u root < seed_demo.sql || goto :error
"%PHP%" ..\web\scripts\seed_messages.php || goto :error
echo.
echo Database ready. Demo password for every account: Sahayog@123
goto :eof

:error
echo Setup failed. Is MySQL running in the XAMPP control panel?
exit /b 1
