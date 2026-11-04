# CINEFIRETV: emulator-only debug UI iteration.
# Never targets the physical Fire TV or the com.lumora release installation.
[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$Online,
    [switch]$Capture
)

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $PSScriptRoot
$serial = 'emulator-5554'
$expectedAvd = 'Lumora_FireTV7_API28'
$adbPath = (Get-Command adb -ErrorAction Stop).Source
$avdOutput = (& $adbPath -s $serial emu avd name 2>&1 | Out-String)
if ($LASTEXITCODE -ne 0 -or $avdOutput -notmatch [regex]::Escape($expectedAvd)) {
    throw "Refusing to run: $serial is not the expected AVD $expectedAvd."
}
Write-Host "Verified emulator: $expectedAvd ($serial)"

$apkPath = Join-Path $repoRoot 'app\build\outputs\apk\debug\app-debug.apk'
if (-not $SkipBuild) {
    $buildArgs = @(':app:assembleDebug', '--console=plain')
    if (-not $Online) { $buildArgs = @('--offline') + $buildArgs }
    $buildTime = [Diagnostics.Stopwatch]::StartNew()
    Push-Location $repoRoot
    try { & (Join-Path $repoRoot 'gradlew.bat') @buildArgs }
    finally { Pop-Location }
    if ($LASTEXITCODE -ne 0) { throw "Debug build failed ($LASTEXITCODE)." }
    Write-Host ("Debug build: {0:N1}s" -f $buildTime.Elapsed.TotalSeconds)
}
if (-not (Test-Path -LiteralPath $apkPath)) {
    throw "Debug APK missing: $apkPath"
}

$installTime = [Diagnostics.Stopwatch]::StartNew()
& $adbPath -s $serial install -r $apkPath
if ($LASTEXITCODE -ne 0) { throw 'Debug APK installation failed.' }
Write-Host ("Debug install: {0:N1}s" -f $installTime.Elapsed.TotalSeconds)
& $adbPath -s $serial shell am start -n 'com.lumora.debug/com.lumora.MainActivity'
if ($LASTEXITCODE -ne 0) { throw 'Failed to launch com.lumora.debug.' }

if ($Capture) {
    Start-Sleep -Seconds 2
    $privateDir = Join-Path (Split-Path -Parent $repoRoot) 'cinefiretv-audit-private\dev-ui-loop'
    [void](New-Item -ItemType Directory -Path $privateDir -Force)
    $pngPath = Join-Path $privateDir ("debug-{0}.png" -f (Get-Date -Format 'yyyyMMdd-HHmmss'))
    $psi = New-Object Diagnostics.ProcessStartInfo
    $psi.FileName = $adbPath
    $psi.Arguments = '-s emulator-5554 exec-out screencap -p'
    $psi.UseShellExecute = $false
    $psi.CreateNoWindow = $true
    $psi.RedirectStandardOutput = $true
    $proc = [Diagnostics.Process]::Start($psi)
    $out = [IO.File]::Create($pngPath)
    try { $proc.StandardOutput.BaseStream.CopyTo($out) }
    finally { $out.Dispose() }
    $proc.WaitForExit()
    if ($proc.ExitCode -ne 0) { throw "Screenshot failed ($($proc.ExitCode))." }
    Write-Host "Private screenshot: $pngPath"
}
Write-Host 'Ready: com.lumora.debug. Release package and its data were not touched.'
