@echo off
chcp 65001 >nul
title Mihomo Dashboard

echo ============================================
echo   Mihomo Dashboard 启动脚本
echo ============================================
echo.

set MIHOMO_DIR=%~dp0..
set MIHOMO_EXE=%MIHOMO_DIR%\mihomo-windows-386-go125.exe
set MIHOMO_CONFIG=%MIHOMO_DIR%\config.yaml
set MIHOMO_API=http://127.0.0.1:9090

:: 检查 mihomo 可执行文件
if not exist "%MIHOMO_EXE%" (
    echo [错误] 找不到 mihomo 内核: %MIHOMO_EXE%
    pause
    exit /b 1
)

:: 检查 / 创建配置文件
if not exist "%MIHOMO_CONFIG%" (
    echo [警告] 配置文件不存在，使用默认配置...
    echo 请将 config.yaml 放在 %MIHOMO_DIR%
)

:: 检查 mihomo 是否已在运行
echo [1/3] 检查 mihomo 内核状态...
curl -s -o nul -w "%%{http_code}" %MIHOMO_API%/ 2>nul | find "200" >nul
if %errorlevel% equ 0 (
    echo [信息] mihomo 内核已在运行中 (端口 9090)
) else (
    echo [2/3] 启动 mihomo 内核...
    start "Mihomo Kernel" /MIN "%MIHOMO_EXE%" -d "%MIHOMO_DIR%" -f "%MIHOMO_CONFIG%"
    echo [等待] 等待 mihomo 内核就绪...

    :: 等待 API 就绪, 最多等 15 秒
    set retry=0
    :wait_api
    timeout /t 1 /nobreak >nul
    set /a retry+=1
    curl -s -o nul "%MIHOMO_API%/" 2>nul
    if %errorlevel% neq 0 (
        if %retry% lss 15 goto wait_api
        echo [警告] mihomo API 未能在 15 秒内就绪，仍将继续启动面板...
    ) else (
        echo [信息] mihomo 内核已就绪
    )
)

:: 启动 Dashboard
echo [3/3] 启动 Mihomo Dashboard...
cd /d "%~dp0"
call gradlew.bat bootRun

pause
