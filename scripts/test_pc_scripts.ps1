$ErrorActionPreference = "Stop"

# Unified Windows verification suite for single-source ultra-slim scripts in tools/windows/
# plus Deploy-V3 Base44/Deflate bootstrap extraction & live blank-cmd simulation.

$root = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
$verJson = Get-Content -LiteralPath (Join-Path $root "version.json") -Raw | ConvertFrom-Json
$wantVer = [string]$verJson.version

# 1. Verify --version CLI output on both Windows scripts
$clipVer = (& cmd /c "`"$root\tools\windows\Airkey_Clipboard_Win.bat`" --version").Trim()
if ($clipVer -notlike "*v$wantVer*Clip-V*") { throw "Unexpected Clip --version: $clipVer" }
$hookVer = (& cmd /c "`"$root\tools\windows\Airkey_Hook_Win.bat`" --version").Trim()
if ($hookVer -notlike "*v$wantVer*Hook-V*") { throw "Unexpected Hook --version: $hookVer" }
Write-Host "[OK] Windows --version: $clipVer | $hookVer"

# 2. Extract Deploy-V3 Base44 bootstraps and verify byte-for-byte against tools/windows/
$tmpDir = Join-Path $env:TEMP ("ak_test_" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $tmpDir | Out-Null
try {
  foreach ($pair in @(
    @("Deploy_Airkey_Win.bat", "Airkey_Clipboard_Win.bat"),
    @("Deploy_Airkey_Hook_Win.bat", "Airkey_Hook_Win.bat")
  )) {
    $bootDst = Join-Path $tmpDir $pair[0]
    Copy-Item (Join-Path $root "android\app\src\main\assets\pc_scripts\$($pair[0])") $bootDst
    & cmd /c "call `"$bootDst`" --extract-only"
    if ($LASTEXITCODE -ne 0) { throw "Bootstrap extract failed: $($pair[0])" }
    $got = [IO.File]::ReadAllBytes((Join-Path $tmpDir $pair[1]))
    $exp = [IO.File]::ReadAllBytes((Join-Path $root "tools\windows\$($pair[1])"))
    if ($got.Length -ne $exp.Length) { throw "Length mismatch for $($pair[1])" }
    for ($i = 0; $i -lt $got.Length; $i++) { if ($got[$i] -ne $exp[$i]) { throw "Byte mismatch at $i for $($pair[1])" } }
  }
  Write-Host "[OK] Deploy-V3 Base44 Windows extract-only matched tools/windows/ byte-for-byte!"

  # 3. Live blank-cmd auto-deploy simulation extracted directly from OutputSessionController.kt
  $fakeHome = Join-Path $tmpDir "fakehome"
  New-Item -ItemType Directory -Path $fakeHome | Out-Null
  foreach ($pair in @(
    @("Deploy_Airkey_Win.bat", "Airkey_Clipboard_Win.bat"),
    @("Deploy_Airkey_Hook_Win.bat", "Airkey_Hook_Win.bat")
  )) {
    $s1 = Join-Path $tmpDir "s1.cmd"
    $s2 = Join-Path $tmpDir "s2.txt"
    & python (Join-Path $root "scripts\extract_autodeploy_from_android.py") `
      --win-boot (Join-Path $root "android\app\src\main\assets\pc_scripts\$($pair[0])") `
      --restored-name $pair[1] --out-stage1 $s1 --out-stage2 $s2
    if ($LASTEXITCODE -ne 0) { throw "extract_autodeploy failed for $($pair[0])" }
    $s1Text = (Get-Content -LiteralPath $s1 -Raw) -replace "Start-Process explorer \('/select,'\+\[char\]34\+\`$env:O\+\[char\]34\)", "Write-Host 'NO_EXPLORER'"
    if ($s1Text -notlike "*IsInputRedirected*" -or $s1Text -notlike "*ReadKey(`$true)*" -or $s1Text -notlike "*KeyAvailable*") {
      throw "Missing zero-echo ReadKey/Esc-abort guard in Windows stage1"
    }
    if ($s1Text.Contains("!")) { throw "Windows stage1 must not contain '!' for cmd delayed-expansion safety" }
    [IO.File]::WriteAllText($s1, $s1Text, [System.Text.Encoding]::ASCII)
    $oldHome = $env:USERPROFILE
    $env:USERPROFILE = $fakeHome
    try {
      & cmd /c "call `"$s1`" < `"$s2`""
      if ($LASTEXITCODE -ne 0) { throw "Live blank-cmd failed for $($pair[1])" }
    } finally { $env:USERPROFILE = $oldHome }
    $got = [IO.File]::ReadAllBytes((Join-Path $fakeHome "Downloads\$($pair[1])"))
    $exp = [IO.File]::ReadAllBytes((Join-Path $root "tools\windows\$($pair[1])"))
    if ($got.Length -ne $exp.Length) { throw "Live cmd length mismatch for $($pair[1])" }
    for ($i = 0; $i -lt $got.Length; $i++) { if ($got[$i] -ne $exp[$i]) { throw "Live cmd byte mismatch at $i for $($pair[1])" } }
  }
  Write-Host "[OK] Live blank-cmd Base44 auto-deploy verified byte-for-byte!"

  # 4. Compile & runtime-test Airkey_Clipboard_Win.bat C# core
  $clipRaw = Get-Content -LiteralPath (Join-Path $root "tools\windows\Airkey_Clipboard_Win.bat") -Raw -Encoding UTF8
  $clipPs = ($clipRaw -split ('###A' + 'KC###'), 2)[1]
  $clipCs = [regex]::Match($clipPs, "(?s)\$cs=@'\r?\n(.*?)\r?\n'@").Groups[1].Value
  Add-Type -TypeDefinition $clipCs -ReferencedAssemblies @("System.Windows.Forms", "System.Drawing")
  if ([AKC.H]::VER -ne $wantVer) { throw "AKC.H.VER mismatch" }
  if ([AKC.H]::Crc([Text.Encoding]::ASCII.GetBytes("123456789")) -ne 0x29B1) { throw "AKC CRC mismatch" }
  $v2plain = [Text.Encoding]::UTF8.GetBytes(("Patient BP 120/80 SpO2 98% `n" * 3000))
  $v2wire = [AKC.H]::Def($v2plain)
  $v2crc = [AKC.H]::Crc($v2wire)
  $asm = New-Object AKC.A
  [byte]$oid = 0; [byte]$oflg = 0; [IntPtr]$ohw = [IntPtr]::Zero; [byte[]]$oraw = $null
  $sf = New-Object byte[] 64; $sf[0] = 0xCC; $sf[1] = 1; $sf[2] = 7; $sf[3] = 3
  $sf[4] = [byte]($v2wire.Length -band 255); $sf[5] = [byte](($v2wire.Length -shr 8) -band 255); $sf[6] = [byte](($v2wire.Length -shr 16) -band 255); $sf[7] = [byte](($v2wire.Length -shr 24) -band 255)
  if ($asm.Feed($sf, [ref]$oid, [ref]$oflg, [ref]$ohw, [ref]$oraw) -ne 0) { throw "V2 start failed" }
  [uint16]$sq = 0
  for ($off = 0; $off -lt $v2wire.Length; $off += 58) {
    $n = [Math]::Min(58, $v2wire.Length - $off)
    $df = New-Object byte[] 64; $df[0] = 0xCC; $df[1] = 2; $df[2] = 7; $df[3] = [byte]$n; $df[4] = [byte]($sq -band 255); $df[5] = [byte](($sq -shr 8) -band 255)
    [Array]::Copy($v2wire, $off, $df, 6, $n)
    if ($asm.Feed($df, [ref]$oid, [ref]$oflg, [ref]$ohw, [ref]$oraw) -ne 0) { throw "V2 data failed" }
    $sq++
  }
  $ef = New-Object byte[] 64; $ef[0] = 0xCC; $ef[1] = 3; $ef[2] = 7; $ef[3] = 3; $ef[4] = [byte]($v2crc -band 255); $ef[5] = [byte](($v2crc -shr 8) -band 255)
  if ($asm.Feed($ef, [ref]$oid, [ref]$oflg, [ref]$ohw, [ref]$oraw) -ne 10 -or $null -eq $oraw -or $oraw.Length -ne $v2plain.Length) { throw "V2 end failed" }
  $bomb = [AKC.H]::Def((New-Object byte[] (420 * 1024)))
  $blocked = $false; try { [void][AKC.H]::Inf($bomb, [AKC.H]::MP) } catch { $blocked = $true }
  if (-not $blocked) { throw "AKC ZipBomb not rejected" }

  # Image adaptive HD JPEG encoding + 18-byte AKIMG multi-part chunking test
  $bmp = New-Object System.Drawing.Bitmap(2400, 1200)
  try {
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    try { $g.Clear([System.Drawing.Color]::White); $g.DrawRectangle([System.Drawing.Pens]::Black, 40, 40, 2320, 1120) } finally { $g.Dispose() }
    [int]$ow = 0; [int]$oh = 0
    $jpg = [AKC.H]::EncImg($bmp, [AKC.H]::IMGP * [AKC.H]::IMGMX, [ref]$ow, [ref]$oh)
    if ($ow -ne 1600 -or $oh -ne 800 -or $jpg.Length -lt 100 -or $jpg[0] -ne 0xFF -or $jpg[1] -ne 0xD8 -or $jpg[$jpg.Length - 2] -ne 0xFF -or $jpg[$jpg.Length - 1] -ne 0xD9) {
      throw "AKC EncImg failed (${ow}x${oh}, len=$($jpg.Length))"
    }
    $pcap = [Math]::Max(2048, [int][Math]::Ceiling($jpg.Length / 3.0))
    $parts = [AKC.H]::PackImg($jpg, $ow, $oh, $pcap)
    if ($parts.Length -lt 2 -or $parts.Length -gt [AKC.H]::IMGMX) { throw "AKC PackImg part count invalid: $($parts.Length)" }
    $expCrc = [AKC.H]::Crc($jpg)
    $msImg = New-Object System.IO.MemoryStream
    for ($pi = 0; $pi -lt $parts.Length; $pi++) {
      $pk = $parts[$pi]
      if ($pk[0] -ne 0xFF -or $pk[1] -ne 0x41 -or $pk[6] -ne 0x01 -or $pk[10] -ne $pi -or $pk[11] -ne $parts.Length) { throw "AKC AKIMG header mismatch at part $pi" }
      $gotW = [int]$pk[12] -bor ([int]$pk[13] -shl 8); $gotH = [int]$pk[14] -bor ([int]$pk[15] -shl 8); $gotC = [int]$pk[16] -bor ([int]$pk[17] -shl 8)
      if ($gotW -ne $ow -or $gotH -ne $oh -or $gotC -ne $expCrc) { throw "AKC AKIMG meta/CRC mismatch" }
      $msImg.Write($pk, 18, $pk.Length - 18)
    }
    $rebuiltImg = $msImg.ToArray(); $msImg.Dispose()
    if ($rebuiltImg.Length -ne $jpg.Length) { throw "AKC AKIMG rebuilt length mismatch" }
    for ($bi = 0; $bi -lt $jpg.Length; $bi++) { if ($rebuiltImg[$bi] -ne $jpg[$bi]) { throw "AKC AKIMG byte mismatch at $bi" } }
  } finally { $bmp.Dispose() }

  # Verify small/medium lab-report screenshot (<=1440px) keeps native resolution in 1 pass
  $bmpSm = New-Object System.Drawing.Bitmap(1280, 720)
  try {
    [int]$sw = 0; [int]$sh = 0
    $sjpg = [AKC.H]::EncImg($bmpSm, [AKC.H]::IMGP * [AKC.H]::IMGMX, [ref]$sw, [ref]$sh)
    if ($sw -ne 1280 -or $sh -ne 720 -or $sjpg.Length -lt 100) { throw "AKC small EncImg failed (${sw}x${sh})" }
  } finally { $bmpSm.Dispose() }

  # Verify Win+Shift+S style 32bpp BI_BITFIELDS CF_DIB decoding & PNG-only clipboard extraction
  $dibW = 16; $dibH = 8
  $dibBytes = New-Object byte[] (40 + 12 + ($dibW * $dibH * 4))
  [Array]::Copy([BitConverter]::GetBytes([int]40), 0, $dibBytes, 0, 4)
  [Array]::Copy([BitConverter]::GetBytes([int]$dibW), 0, $dibBytes, 4, 4)
  [Array]::Copy([BitConverter]::GetBytes([int]$dibH), 0, $dibBytes, 8, 4)
  [Array]::Copy([BitConverter]::GetBytes([uint16]1), 0, $dibBytes, 12, 2)
  [Array]::Copy([BitConverter]::GetBytes([uint16]32), 0, $dibBytes, 14, 2)
  [Array]::Copy([BitConverter]::GetBytes([int]3), 0, $dibBytes, 16, 4) # BI_BITFIELDS
  [Array]::Copy([BitConverter]::GetBytes([uint32]0x00FF0000), 0, $dibBytes, 40, 4)
  [Array]::Copy([BitConverter]::GetBytes([uint32]0x0000FF00), 0, $dibBytes, 44, 4)
  [Array]::Copy([BitConverter]::GetBytes([uint32]0x000000FF), 0, $dibBytes, 48, 4)
  $dibImg = [AKC.H]::DibToBmp($dibBytes)
  try {
    if ($null -eq $dibImg -or $dibImg.Width -ne $dibW -or $dibImg.Height -ne $dibH) { throw "AKC DibToBmp BI_BITFIELDS failed" }
  } finally { if ($null -ne $dibImg) { $dibImg.Dispose() } }

  # Verify PNG-only clipboard format (no CF_BITMAP), matching Win+Shift+S / Office
  if ([System.Threading.Thread]::CurrentThread.GetApartmentState() -ne [System.Threading.ApartmentState]::STA) {
    throw "Expected STA apartment state in PowerShell 5.1"
  }
  $srcPng = New-Object System.Drawing.Bitmap(48, 32)
  $msPng = New-Object System.IO.MemoryStream
  $pngStream = $null
  try {
    $srcPng.Save($msPng, [System.Drawing.Imaging.ImageFormat]::Png)
    $pngStream = New-Object System.IO.MemoryStream(, $msPng.ToArray())
    $dobj = New-Object System.Windows.Forms.DataObject
    $dobj.SetData("PNG", $false, $pngStream)
    [System.Windows.Forms.Clipboard]::SetDataObject($dobj, $true)
    if (-not [AKC.H]::IsPureSnip()) { throw "AKC IsPureSnip must be true for PNG-only screenshot" }
    $got = [AKC.H]::GetClipImg()
    try {
      if ($null -eq $got -or $got.Width -ne 48 -or $got.Height -ne 32) { throw "AKC GetClipImg failed on PNG-only clipboard format" }
      if ([AKC.H]::ImgSig($got) -eq 0) { throw "AKC ImgSig returned 0" }
    } finally { if ($null -ne $got) { $got.Dispose() } }

    # Verify browser/Word HTML+PNG copy and plain text are excluded from auto-send
    $dobjHtml = New-Object System.Windows.Forms.DataObject
    $dobjHtml.SetData("PNG", $false, (New-Object System.IO.MemoryStream(, $msPng.ToArray())))
    $dobjHtml.SetData("HTML Format", $false, "<html><body><img/></body></html>")
    [System.Windows.Forms.Clipboard]::SetDataObject($dobjHtml, $true)
    if ([AKC.H]::IsPureSnip()) { throw "AKC IsPureSnip must reject HTML+PNG browser/Word copy" }
    [System.Windows.Forms.Clipboard]::SetText("Airkey plain text")
    if ([AKC.H]::IsPureSnip()) { throw "AKC IsPureSnip must reject plain text" }
  } finally {
    try { [System.Windows.Forms.Clipboard]::Clear() } catch {}
    if ($null -ne $pngStream) { $pngStream.Dispose() }
    $msPng.Dispose(); $srcPng.Dispose()
  }
  Write-Host "[OK] Airkey_Clipboard_Win.bat compiled & passed V2 Deflate + ZipBomb + HD AKIMG + Win+Shift+S PNG/BI_BITFIELDS + Auto-Snip filter!"

  # 5. Compile & runtime-test Airkey_Hook_Win.bat C# core
  $hookRaw = Get-Content -LiteralPath (Join-Path $root "tools\windows\Airkey_Hook_Win.bat") -Raw -Encoding UTF8
  $hookPs = ($hookRaw -split ('###A' + 'KH###'), 2)[1]
  $hookCs = [regex]::Match($hookPs, "(?s)\$cs=@'\r?\n(.*?)\r?\n'@").Groups[1].Value
  Add-Type -TypeDefinition $hookCs -ReferencedAssemblies @("System.Windows.Forms", "System.Drawing")
  if ([AKH.C]::VER -ne $wantVer) { throw "AKH.C.VER mismatch" }
  $expSz = if ([IntPtr]::Size -eq 8) { 40 } else { 28 }
  if ([AKH.I]::Sz() -ne $expSz) { throw "AKH INPUT size mismatch" }
  if ([AKH.C]::Crc([Text.Encoding]::ASCII.GetBytes("123456789"), 0, 9) -ne 0x29B1) { throw "AKH CRC mismatch" }
  $txtPlain = ([char]0x60A3) + ([char]0x8005) + "62; SpO" + ([char]0x2082) + " 98%, kg/m" + ([char]0x00B2) + "`nLine1`tTab`nEmoji" + [char]::ConvertFromUtf32(0x1F600) + "!"
  $txtComp = ($txtPlain + " CRP 18.6mg/L`n") * 25
  foreach ($tc in @(@{ T = $txtPlain; C = $false }, @{ T = $txtComp; C = $true })) {
    $tu8 = [Text.Encoding]::UTF8.GetBytes($tc.T)
    if ($tc.C) { $df = [AKH.C]::Def($tu8); $body = New-Object byte[] (1 + $df.Length); $body[0] = 0xFE; [Array]::Copy($df, 0, $body, 1, $df.Length) } else { $body = $tu8 }
    $tcrc = [AKH.C]::Crc($body, 0, $body.Length)
    $full = New-Object byte[] ($body.Length + 2); [Array]::Copy($body, 0, $full, 0, $body.Length); $full[$body.Length] = [byte](($tcrc -shr 8) -band 255); $full[$body.Length + 1] = [byte]($tcrc -band 255)
    $fsm = New-Object AKH.F; [byte[]]$comp = $null
    if (-not $fsm.K(0x82, 100, [ref]$comp)) { throw "F19 not swallowed" }
    $t = 101
    for ($i = 0; $i -lt $full.Length; $i++) {
      $bv = [int]$full[$i]; $hi = ($bv -shr 4) -band 15; $lo = $bv -band 15
      $vkHi = [uint32](0x41 + $hi); $vkLo = if ($lo -lt 10) { [uint32](0x51 + $lo) } else { [uint32](0x32 + ($lo - 10)) }
      $pair = if (($i % 2) -eq 0) { @($vkHi, $vkLo) } else { @($vkLo, $vkHi) }
      foreach ($vk in $pair) { if (-not $fsm.K($vk, $t, [ref]$comp)) { throw "chord key not swallowed" }; $t += 1 }
    }
    if (-not $fsm.K(0x83, $t, [ref]$comp) -or $null -eq $comp -or $comp.Length -ne $full.Length) { throw "F20 failed" }
    $dec = $null; if (-not [AKH.C]::Dec($comp, [ref]$dec) -or $dec -ne $tc.T) { throw "AKH V3 decode mismatch" }
  }
  $bDef = [AKH.C]::Def((New-Object byte[] (70 * 1024)))
  $bBody = New-Object byte[] (1 + $bDef.Length); $bBody[0] = 0xFE; [Array]::Copy($bDef, 0, $bBody, 1, $bDef.Length)
  $bCrc = [AKH.C]::Crc($bBody, 0, $bBody.Length)
  $bFrm = New-Object byte[] ($bBody.Length + 2); [Array]::Copy($bBody, 0, $bFrm, 0, $bBody.Length); $bFrm[$bBody.Length] = [byte](($bCrc -shr 8) -band 255); $bFrm[$bBody.Length + 1] = [byte]($bCrc -band 255)
  $decBomb = $null; if ([AKH.C]::Dec($bFrm, [ref]$decBomb)) { throw "AKH ZipBomb not rejected" }
  $fsm2 = New-Object AKH.F; [byte[]]$comp2 = $null
  [void]$fsm2.K(0x82, 500, [ref]$comp2); [void]$fsm2.K(0x41, 501, [ref]$comp2); [void]$fsm2.K(0x42, 502, [ref]$comp2)
  if (-not $fsm2.K(0x83, 503, [ref]$comp2) -or $null -eq $comp2 -or $comp2.Length -ne 0) { throw "Fault frame isolation failed" }
  [void]$fsm2.K(0x82, 600, [ref]$comp2)
  if (-not $fsm2.K(0x20, 601, [ref]$comp2) -or -not $fsm2.Rx) { throw "Stray non-chord key must be swallowed until F20" }
  if (-not $fsm2.K(0x83, 602, [ref]$comp2) -or $null -eq $comp2 -or $comp2.Length -ne 0) { throw "Stray key frame drop failed" }
  [void]$fsm2.K(0x82, 1000, [ref]$comp2); if ($fsm2.K(0x1B, 1010, [ref]$comp2) -or $fsm2.Rx) { throw "ESC failed" }
  [void]$fsm2.K(0x82, 2000, [ref]$comp2); if ($fsm2.K(0x41, 4000, [ref]$comp2) -or $fsm2.Rx) { throw "Timeout failed" }
  if ([AKH.I]::Nc("a`nb`r`nc`rd") -ne "a`r`nb`r`nc`r`nd") { throw "AKH Nc mismatch" }
  Write-Host "[OK] Airkey_Hook_Win.bat compiled & passed INPUT=${expSz}B, V3 2-Key chord, Deflate, ZipBomb & safety valves!"
} finally {
  Remove-Item -LiteralPath $tmpDir -Recurse -Force -EA SilentlyContinue
}
