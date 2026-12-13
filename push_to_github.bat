@echo off
(
    cd /d "%~dp0"

    echo ==================================================
    echo   Warehouse Management - GitHub Push Script
    echo ==================================================
    echo.

    git rev-parse --is-inside-work-tree >nul 2>&1
    if errorlevel 1 (
        echo Initializing git repository...
        git init
    )

    git remote get-url origin >nul 2>&1
    if errorlevel 1 (
        echo Adding remote origin...
        git remote add origin https://github.com/Ramyasree1725/warehouse.git
    )

    echo Staging all files...
    git add -A

    echo Committing changes...
    git commit -m "Add extended Enterprise WMS modules - 10k+ LOC"

    git branch -M main

    echo Syncing with remote origin/main...
    git pull origin main --rebase --autostash
    if errorlevel 1 (
        echo.
        echo [ERROR] Rebase pull failed. Aborting rebase...
        git rebase --abort >nul 2>&1
        pause
        exit /b 1
    )

    echo Pushing to GitHub origin/main...
    git push -u origin main
    if errorlevel 1 (
        echo.
        echo [ERROR] Push failed. Please check the error above.
    ) else (
        echo.
        echo [SUCCESS] Code pushed to https://github.com/Ramyasree1725/warehouse
    )

    echo.
    pause
    exit /b 0
)
