@echo off
chcp 65001 >nul
setlocal
set "SCRIPT_DIR=%~dp0"
echo Starting CareKey Clipboard Tray (Ctrl+Alt+S: Send Clipboard, Ctrl+Alt+C: Copy & Send)...
start "" /b powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -File "%SCRIPT_DIR%carekey_clip_win.ps1" -Mode Tray
endlocal
