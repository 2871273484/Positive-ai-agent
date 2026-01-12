@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

echo ================================
echo Len AI Agent 环境检查
echo ================================
echo.

set PASS=0
set FAIL=0
set WARN=0

:: 检查 Java
echo 检查 Java...
java -version >nul 2>&1
if %errorlevel% equ 0 (
    for /f "tokens=3" %%g in ('java -version 2^>^&1 ^| findstr /i "version"') do (
        set JAVA_VERSION=%%g
        set JAVA_VERSION=!JAVA_VERSION:"=!
    )
    echo [32m✓[0m Java 已安装: !JAVA_VERSION!
    set /a PASS+=1
) else (
    echo [31m✗[0m 未安装 Java
    echo   请访问 https://adoptium.net/ 下载安装 Java 21
    set /a FAIL+=1
)
echo.

:: 检查 Maven
echo 检查 Maven...
mvn -version >nul 2>&1
if %errorlevel% equ 0 (
    for /f "tokens=3" %%g in ('mvn -version ^| findstr /i "Apache Maven"') do (
        set MVN_VERSION=%%g
    )
    echo [32m✓[0m Maven 已安装: !MVN_VERSION!
    set /a PASS+=1
) else (
    echo [31m✗[0m 未安装 Maven
    echo   请访问 https://maven.apache.org/download.cgi 下载安装
    set /a FAIL+=1
)
echo.

:: 检查 Ollama
echo 检查 Ollama...
ollama --version >nul 2>&1
if %errorlevel% equ 0 (
    for /f "tokens=*" %%g in ('ollama --version 2^>^&1') do (
        set OLLAMA_VERSION=%%g
    )
    echo [32m✓[0m Ollama 已安装: !OLLAMA_VERSION!
    set /a PASS+=1
    
    :: 检查 Ollama 服务
    echo 检查 Ollama 服务...
    curl -s http://localhost:11434/api/tags >nul 2>&1
    if !errorlevel! equ 0 (
        echo [32m✓[0m Ollama 服务运行中 (http://localhost:11434)
        set /a PASS+=1
        
        :: 检查模型
        echo 检查 qwen2.5:3b 模型...
        ollama list | findstr /i "qwen2.5:3b" >nul 2>&1
        if !errorlevel! equ 0 (
            echo [32m✓[0m qwen2.5:3b 模型已安装
            set /a PASS+=1
        ) else (
            echo [33m⚠[0m qwen2.5:3b 模型未安装
            echo   请运行: ollama pull qwen2.5:3b
            set /a WARN+=1
        )
    ) else (
        echo [33m⚠[0m Ollama 服务未运行
        echo   Ollama 应该在后台自动运行，请检查系统托盘
        set /a WARN+=1
    )
) else (
    echo [31m✗[0m 未安装 Ollama
    echo   请访问 https://ollama.ai/ 下载安装
    set /a FAIL+=1
)
echo.

:: 检查 MySQL (可选)
echo 检查 MySQL (可选)...
mysql --version >nul 2>&1
if %errorlevel% equ 0 (
    for /f "tokens=*" %%g in ('mysql --version') do (
        set MYSQL_VERSION=%%g
    )
    echo [32m✓[0m MySQL 已安装
    set /a PASS+=1
) else (
    echo [33m⚠[0m MySQL 未安装 (如不需要持久化对话记忆，可忽略)
    set /a WARN+=1
)
echo.

:: 检查端口占用
echo 检查端口占用...
netstat -an | findstr ":8080.*LISTENING" >nul 2>&1
if %errorlevel% equ 0 (
    echo [33m⚠[0m 端口 8080 已被占用
    echo   请修改 application-local.yml 中的端口配置
    set /a WARN+=1
) else (
    echo [32m✓[0m 端口 8080 可用
    set /a PASS+=1
)
echo.

:: 检查 GPU (可选)
echo 检查 GPU (可选)...
nvidia-smi >nul 2>&1
if %errorlevel% equ 0 (
    for /f "tokens=*" %%g in ('nvidia-smi --query-gpu^=name --format^=csv^,noheader') do (
        set GPU_NAME=%%g
        goto :gpu_found
    )
    :gpu_found
    echo [32m✓[0m 检测到 NVIDIA GPU: !GPU_NAME!
    echo   Ollama 将使用 GPU 加速
    set /a PASS+=1
) else (
    echo [33m⚠[0m 未检测到 NVIDIA GPU (将使用 CPU 运行)
    echo   性能可能较慢，建议使用 GPU
    set /a WARN+=1
)
echo.

:: 总结
echo ================================
echo 检查结果总结
echo ================================
echo [32m通过: %PASS%[0m
echo [33m警告: %WARN%[0m
echo [31m失败: %FAIL%[0m
echo.

if %FAIL% equ 0 (
    echo [32m✓ 环境检查通过！可以启动应用。[0m
    echo.
    echo 启动命令:
    echo   mvn spring-boot:run -Dspring-boot.run.profiles=local
    echo.
    echo 或者在 IDE 中运行 PositiveAiAgentApplication.java
    echo.
    pause
    exit /b 0
) else (
    echo [31m✗ 环境检查失败！请先解决上述问题。[0m
    echo.
    echo 常见解决方案:
    echo   1. 安装 Java 21: https://adoptium.net/
    echo   2. 安装 Maven: https://maven.apache.org/download.cgi
    echo   3. 安装 Ollama: https://ollama.ai/
    echo   4. 拉取模型: ollama pull qwen2.5:3b
    echo.
    pause
    exit /b 1
)
