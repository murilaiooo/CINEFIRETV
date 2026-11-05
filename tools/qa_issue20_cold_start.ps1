param(
    [string]$Serial = "emulator-5554",
    [string]$Package = "com.lumora.debug",
    [int]$Iterations = 10
)

$ErrorActionPreference = "Stop"
if ($Iterations -lt 5 -or $Iterations -gt 30) { throw "Iterations must be 5..30." }
if ($Serial -ne "emulator-5554" -or $Package -ne "com.lumora.debug") {
    throw "Refusing non-synthetic debug emulator target."
}

function AdbText([string[]]$AdbArgs) {
    $lines = & adb -s $Serial @AdbArgs 2>&1
    if ($LASTEXITCODE -ne 0) { throw "ADB command failed (exit $LASTEXITCODE): $($lines -join ' ')" }
    return ($lines -join "`n")
}

# An Android activity crash can leave "am start -W" waiting indefinitely.
# Bound every measured launch, kill only that ADB client on timeout, and stop
# the benchmark without claiming partial samples as a performance result.
function StartActivityBounded([int]$Sample) {
    $client = $null
    try {
        # Windows PowerShell's Start-Process -PassThru can expose a null ExitCode
        # even after WaitForExit(). Launch through .NET to retain a real exit code.
        $startInfo = New-Object System.Diagnostics.ProcessStartInfo
        $startInfo.FileName = (Get-Command adb -ErrorAction Stop).Source
        $startInfo.Arguments = "-s $Serial shell am start -W -n $Package/com.lumora.MainActivity"
        $startInfo.UseShellExecute = $false
        $startInfo.RedirectStandardOutput = $true
        $startInfo.RedirectStandardError = $true
        $client = [System.Diagnostics.Process]::Start($startInfo)
        if (-not $client.WaitForExit(15000)) {
            $client.Kill()
            [void]$client.WaitForExit(2000)
            throw "Cold-start sample $Sample exceeded 15s: benchmark ABORTED (not a PASS)."
        }
        # am start -W emits only a few lines, so post-exit stream reads are bounded.
        $output = $client.StandardOutput.ReadToEnd()
        $errors = $client.StandardError.ReadToEnd()
        if ($client.ExitCode -ne 0) {
            throw "Cold-start sample $Sample failed (ADB exit $($client.ExitCode)): $output $errors"
        }
        return $output
    } finally {
        if ($null -ne $client) { $client.Dispose() }
    }
}

$hardware = (AdbText @("shell", "getprop", "ro.hardware")).Trim()
$sdk = (AdbText @("shell", "getprop", "ro.build.version.sdk")).Trim()
if ($hardware -ne "ranchu" -or $sdk -ne "28") {
    throw "Refusing unsafe device hardware=$hardware sdk=$sdk."
}
$installed = AdbText @("shell", "pm", "path", $Package)
if ($installed -notmatch "package:") { throw "Debug application not installed." }

$samples = [System.Collections.Generic.List[int]]::new()
for ($i = 1; $i -le $Iterations; $i++) {
    [void](AdbText @("shell", "am", "force-stop", $Package))
    Start-Sleep -Milliseconds 500
    $output = StartActivityBounded $i
    $match = [regex]::Match($output, "(?m)^TotalTime:\s*(\d+)\s*$")
    if (-not $match.Success) { throw "Missing Android ActivityManager TotalTime on sample $i. $output" }
    $ms = [int]$match.Groups[1].Value
    $samples.Add($ms)
    Write-Output "cold_start sample=$i totalMs=$ms"
    Start-Sleep -Milliseconds 750
}

$sorted = @($samples | Sort-Object)
$p50 = $sorted[[int][math]::Ceiling($Iterations * 0.50) - 1]
$p95 = $sorted[[int][math]::Ceiling($Iterations * 0.95) - 1]
$average = [math]::Round(($samples | Measure-Object -Average).Average, 1)
Write-Output "SUMMARY device=$Serial sdk=$sdk app=$Package samples=$Iterations p50Ms=$p50 p95Ms=$p95 meanMs=$average minMs=$($sorted[0]) maxMs=$($sorted[-1])"
