@echo off
set Path=C:\Program Files\Nodejs;%Path%
cd /d "%~dp0frontend"
echo Starting frontend...
npm run dev
pause
