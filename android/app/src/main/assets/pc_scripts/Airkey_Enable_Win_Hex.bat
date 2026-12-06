@echo off
setlocal
title Airkey - Windows Unicode Hex (EnableHexNumpad)
echo ====================================================
echo   Airkey - Windows Unicode Hex Registry Helper
echo   Mode: Windows Unicode (Hex) / Alt + Numpad+ + HEX
echo ====================================================
echo.
echo [Current Codepage]
chcp
echo.
echo [Current Registry Status]
reg query "HKCU\Control Panel\Input Method" /v EnableHexNumpad 2>nul
if errorlevel 1 echo   EnableHexNumpad is NOT set (disabled by default).
echo.
echo   [1] Enable Windows Unicode Hex (No Admin Needed) [Default]
echo   [2] Disable / Restore Default
echo   [3] Exit
echo.
set "ACT=1"
set /p "ACT=Select [1/2/3] (Enter=1): "
if "%ACT%"=="3" goto :eof
if "%ACT%"=="2" (
    reg delete "HKCU\Control Panel\Input Method" /v EnableHexNumpad /f >nul 2>&1
    echo.
    echo [OK] EnableHexNumpad removed. Sign out or restart Windows to apply.
    pause
    goto :eof
)
reg add "HKCU\Control Panel\Input Method" /v EnableHexNumpad /t REG_SZ /d 1 /f >nul
if errorlevel 1 (
    echo.
    echo [ERROR] Failed to write registry value.
    pause
    exit /b 1
)
echo.
echo [OK] EnableHexNumpad=1 saved (HKCU\Control Panel\Input Method).
echo.
echo IMPORTANT: Windows kernel only reads this setting at logon.
echo You MUST sign out or restart Windows ONCE to take effect.
echo After that, select "Windows Unicode (Hex)" in Airkey App (no script needed).
echo.
set "DO_LOGOFF=N"
set /p "DO_LOGOFF=Sign out now to apply immediately? [y/N]: "
if /i "%DO_LOGOFF%"=="Y" logoff
endlocal
