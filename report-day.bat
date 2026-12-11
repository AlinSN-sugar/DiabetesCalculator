@echo off
rem Отчёт «Хронология суток»: сахар (Nightscout) + записи журнала (GitHub) -> PDF
rem Токен GitHub хранится в token.txt рядом со скриптом (создаётся при первом запуске)
setlocal enabledelayedexpansion
set "DIR=%~dp0"
if not exist "%DIR%token.txt" (
  set /p TOKEN=Введите токен GitHub: 
  >"%DIR%token.txt" echo !TOKEN!
)
set /p GTOKEN=<"%DIR%token.txt"
set "URL=file:///%DIR:\=/%report-live.html?t=%GTOKEN%"
set "PDF=%DIR%Отчёт-за-сутки-%date:~6,4%-%date:~3,2%-%date:~0,2%.pdf"
if exist "%PDF%" del "%PDF%"
set "EDGE=C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
if not exist "%EDGE%" set "EDGE=C:\Program Files\Microsoft\Edge\Application\msedge.exe"
"%EDGE%" --headless --disable-gpu --no-pdf-header-footer --virtual-time-budget=20000 --print-to-pdf="%PDF%" "%URL%"
if exist "%PDF%" (
  start "" "%PDF%"
) else (
  echo PDF не создан. Откройте report-live.html в браузере и напечатайте в PDF вручную.
  pause
)
endlocal
