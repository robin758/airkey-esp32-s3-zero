@echo off
setlocal EnableDelayedExpansion
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=ce01d1e62843ebae5113529012b0dff93f0d023458c6cdbab275a3161241de1b"
set "P=$ErrorActionPreference='Stop';try{"
set "P=%P%$t=Get-Content -LiteralPath $env:F -Raw;"
set "P=%P%$b=($t -split ('---AK'+'B64---'),2)[1] -replace '\s','';"
set "P=%P%$ms=New-Object IO.MemoryStream(,[Convert]::FromBase64String($b));"
set "P=%P%$cm=[IO.Compression.CompressionMode]0;$ds=New-Object IO.Compression.DeflateStream($ms,$cm);"
set "P=%P%$os=New-Object IO.MemoryStream;$ds.CopyTo($os);$r=$os.ToArray();"
set "P=%P%$s=[BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($r));"
set "P=%P%if(($s -replace '-','').ToLower() -ne $env:H){throw 'SHA mismatch'};"
set "P=%P%[IO.File]::WriteAllBytes($env:O,$r);Write-Host ('[OK] '+$env:O);"
set "P=%P%}catch{Write-Host ('[FAIL] '+$_.Exception.Message);exit 1}"
powershell -NoP -Ep Bypass -C "%P%"
if errorlevel 1 (pause & exit /b 1)
if /i "!A1!"=="--extract-only" exit /b 0
call "%O%"
exit /b 0
---AKB64---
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
z5TIixlcAIvcBR7/Cw==
