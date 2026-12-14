@echo off
chcp 65001 >nul
title 校园二手交易数据分析与可视化系统
cd /d "%~dp0"

echo ============================================================
echo   校园二手交易数据分析与可视化系统
echo ============================================================

if not exist "target\campus-secondhand-analytics.jar" (
    echo 未找到已打包的 jar，开始使用 Maven 打包...
    if exist "mvnw.cmd" (
        call mvnw.cmd -DskipTests package
    ) else (
        call mvn -DskipTests package
    )
    if errorlevel 1 (
        echo.
        echo 打包失败，请检查是否已安装 JDK 21 与 Maven。
        pause
        exit /b 1
    )
)

echo.
echo 启动中，请稍候…… 浏览器访问 http://localhost:8080
echo 关闭本窗口即可停止服务。
echo.
java -Dfile.encoding=UTF-8 -jar target\campus-secondhand-analytics.jar
pause
