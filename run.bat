@echo off
chcp 65001 >nul
setlocal
cd /d "%~dp0"
where java >nul 2>nul
if errorlevel 1 (
  echo Java 17 이상을 설치한 후 다시 실행하세요.
  pause
  exit /b 1
)
if exist DB.jar (
  java -Dfile.encoding=UTF-8 -jar DB.jar %*
  if errorlevel 1 pause
  exit /b
)
if not exist target\DB-1.0.0.jar (
  where mvn >nul 2>nul
  if errorlevel 1 (
    echo JDK 17 이상과 Maven을 설치한 뒤 mvn clean verify를 실행하세요.
    pause
    exit /b 1
  )
  call mvn clean verify
  if errorlevel 1 (
    pause
    exit /b 1
  )
)
java -Dfile.encoding=UTF-8 -jar target\DB-1.0.0.jar %*
if errorlevel 1 pause
