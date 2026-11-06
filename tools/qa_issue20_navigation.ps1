param(
    [ValidateSet('home','live','movies','series','search','earlysearch','playback','playercontrols','playertracks','playerstress','lifecycle','settings','secondary','tls','captionlayout','largevod','largelive')]
    [string[]]$Modes = @('home','live','movies','series','search','earlysearch','playback','lifecycle','settings','secondary','tls','captionlayout'),
    [string]$EvidenceDirectory = (Join-Path (Join-Path (Split-Path -Parent $PSScriptRoot) 'private\debug-history') ('issue20-navigation-' + (Get-Date -Format 'yyyyMMdd-HHmmss')))
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$evidenceRoot = [IO.Path]::GetFullPath((Join-Path (Split-Path -Parent $PSScriptRoot) 'private\debug-history')) + [IO.Path]::DirectorySeparatorChar
$destination = [IO.Path]::GetFullPath($EvidenceDirectory)
if (-not $destination.StartsWith($evidenceRoot, [StringComparison]::OrdinalIgnoreCase)) {
    throw 'Evidence must stay inside the private debug-backups directory, outside Git.'
}
$adbCommand = Get-Command adb -ErrorAction SilentlyContinue
$adbPath = if ($null -ne $adbCommand) { $adbCommand.Source } else {
    Join-Path $env:LOCALAPPDATA 'Android\Sdk\platform-tools\adb.exe'
}
if (-not (Test-Path -LiteralPath $adbPath)) { throw 'ADB not found.' }
function AdbText([string[]]$AdbArgs) {
    $lines = & $adbPath -s emulator-5554 @AdbArgs 2>&1
    if ($LASTEXITCODE -ne 0) { throw 'ADB precondition command failed.' }
    return ($lines -join "`n").Trim()
}
if ((AdbText @('shell','getprop','ro.hardware')) -ne 'ranchu' -or
    (AdbText @('shell','getprop','ro.build.version.sdk')) -ne '28') {
    throw 'Requires emulator-5554, ranchu, Android API 28.'
}
foreach ($package in @('com.lumora.debug','com.lumora.debug.test')) {
    if ((AdbText @('shell','pm','path',$package)) -notmatch '^package:') {
        throw "Required isolated package missing: $package"
    }
}
[void][IO.Directory]::CreateDirectory($destination)
$navigationGate = [Threading.Mutex]::new($false, 'Local\CINEFIRETV.Issue20.emulator5554')
$navigationGateHeld = $navigationGate.WaitOne(0)
if (-not $navigationGateHeld) {
    $navigationGate.Dispose()
    throw 'Another navigation suite owns emulator-5554; refusing overlapping instrumentation.'
}
try {
foreach ($mode in $Modes) {
    $client = $null
    try {
        $info = New-Object System.Diagnostics.ProcessStartInfo
        $info.FileName = $adbPath
        $info.Arguments = "-s emulator-5554 shell am instrument -w -e testMode $mode com.lumora.debug.test/com.lumora.qa.Issue20ViewStressInstrumentation"
        $info.UseShellExecute = $false
        $info.CreateNoWindow = $true
        $info.RedirectStandardOutput = $true
        $info.RedirectStandardError = $true
        $client = [Diagnostics.Process]::Start($info)
        $stdout = $client.StandardOutput.ReadToEndAsync()
        $stderr = $client.StandardError.ReadToEndAsync()
        $timeout = if ($mode -in @('largevod','largelive')) { 240000 } elseif ($mode -eq 'playerstress') { 120000 } elseif ($mode -eq 'playback') { 150000 } else { 90000 }
        if (-not $client.WaitForExit($timeout)) {
            $client.Kill()
            [void]$client.WaitForExit(2000)
            # Stop only the synthetic debug process so no orphan runner injects more keys.
            [void](AdbText @('shell','am','force-stop','com.lumora.debug'))
            throw "FAIL mode=$mode hostTimeoutMs=$timeout"
        }
        $output = $stdout.GetAwaiter().GetResult()
        $errorOutput = $stderr.GetAwaiter().GetResult()
        [IO.File]::WriteAllText((Join-Path $destination ($mode + '.log')), $output + $errorOutput)
        $summary = @($output -split '\r?\n' | Where-Object { $_ -match '^INSTRUMENTATION_RESULT: summary=' })
        $codes = @($output -split '\r?\n' | Where-Object { $_ -match '^INSTRUMENTATION_CODE:\s*-1\s*$' })
        if ($client.ExitCode -ne 0 -or $summary.Count -ne 1 -or $codes.Count -ne 1 -or
            $summary[0] -notmatch ('summary=PASS screen=' + [regex]::Escape($mode) + '\b')) {
            throw "FAIL mode=$mode hostExit=$($client.ExitCode) evidence=$destination output=$output $errorOutput"
        }
        Write-Output $summary[0]
    } finally {
        if ($null -ne $client) { $client.Dispose() }
    }
}
Write-Output "SUMMARY PASS modes=$($Modes -join ',') device=emulator-5554 package=com.lumora.debug evidence=$destination"
} finally {
    if ($navigationGateHeld) { $navigationGate.ReleaseMutex() }
    $navigationGate.Dispose()
}