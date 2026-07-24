@echo off
set JAVA_HOME=C:\Program Files\Java\jdk1.8.0_202
set MAVEN_HOME=C:\Program Files\Maven
set Path=%JAVA_HOME%\bin;%MAVEN_HOME%\bin;%Path%
cd /d "%~dp0backend"
echo Starting backend...
mvn spring-boot:run
pause
