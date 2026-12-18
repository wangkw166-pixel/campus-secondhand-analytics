@echo off
chcp 65001 >nul
title 推送源码到 Git 远程仓库
cd /d "%~dp0"

echo ============================================================
echo   校园二手交易数据分析与可视化系统 - 一键推送到远程仓库
echo ============================================================
echo.

echo 当前分支：master
echo 本地提交数：
git rev-list --count HEAD
echo.

echo 推送前请先在 Gitee 或 GitHub 创建一个【空仓库】，
echo 注意：不要勾选"使用 README 初始化"、不要添加 .gitignore 或许可证。
echo 创建后复制仓库地址，形如：
echo   https://gitee.com/你的账号/campus-secondhand-analytics.git
echo   https://github.com/你的账号/campus-secondhand-analytics.git
echo.

set /p REPO_URL=请粘贴仓库地址后按回车：

if "%REPO_URL%"=="" (
    echo [错误] 仓库地址不能为空，已退出。
    pause
    exit /b 1
)

echo.
echo 正在配置远程仓库 origin ...
git remote remove origin 2>nul
git remote add origin "%REPO_URL%"

echo 正在推送 master 分支到 origin ...
git push -u origin master

if errorlevel 1 (
    echo.
    echo [推送失败] 常见原因与处理：
    echo   1. 账号未登录：按弹窗提示输入 Gitee 账号密码，或 GitHub 用户名 + 个人访问令牌 Token
    echo   2. 仓库非空：请重新创建一个完全空的仓库，不要勾选 README 初始化
    echo   3. 网络问题：检查网络后重新运行本脚本
    echo 修正后可重新运行本脚本，无需改动本地提交。
    pause
    exit /b 1
)

echo.
echo ============================================================
echo   推送成功！
echo   仓库地址：%REPO_URL%
echo ============================================================
echo.
echo 请把上面的仓库地址发给 WorkBuddy，用于回填任务书与实训报告。
pause
