param(
    [string]$Serial = "emulator-5554",
    [int]$Iterations = 2
)

$ErrorActionPreference = "Stop"
if ($Serial -ne "emulator-5554" -or $Iterations -lt 2 -or $Iterations -gt 5) {
    throw "Only the disposable emulator-5554, 2..5 runs, is permitted."
}

function AdbText([string[]]$AdbArgs) {
    $lines = & adb -s $Serial @AdbArgs 2>&1
    if ($LASTEXITCODE -ne 0) { throw "ADB command failed: $($lines -join ' ')" }
    return ($lines -join "`n").Trim()
}

$hardware = AdbText @("shell", "getprop", "ro.hardware")
$sdk = AdbText @("shell", "getprop", "ro.build.version.sdk")
if ($hardware -ne "ranchu" -or $sdk -ne "28") {
    throw "Refusing non-Android-9 emulator: hardware=$hardware sdk=$sdk"
}
foreach ($package in @("com.lumora.qa", "com.lumora.qa.test")) {
    if ((AdbText @("shell", "pm", "path", $package)) -notmatch "^package:") {
        throw "Required isolated package not installed: $package"
    }
}

function RunQaInstrumentBounded {
    $client = $null
    try {
        $info = New-Object System.Diagnostics.ProcessStartInfo
        $info.FileName = (Get-Command adb -ErrorAction Stop).Source
        $info.Arguments = "-s $Serial shell am instrument -w -e testMode backup com.lumora.qa.test/com.lumora.qa.Issue20ViewStressInstrumentation"
        $info.UseShellExecute = $false
        $info.RedirectStandardOutput = $true
        $info.RedirectStandardError = $true
        $client = [System.Diagnostics.Process]::Start($info)
        if (-not $client.WaitForExit(45000)) {
            $client.Kill()
            [void]$client.WaitForExit(2000)
            throw "QA backup instrumentation exceeded 45s; run aborted."
        }
        $textOut = $client.StandardOutput.ReadToEnd()
        $textErr = $client.StandardError.ReadToEnd()
        if ($client.ExitCode -ne 0) {
            throw "QA backup ADB exit $($client.ExitCode): $textOut $textErr"
        }
        return $textOut
    } finally {
        if ($null -ne $client) { $client.Dispose() }
    }
}

$summaries = [System.Collections.Generic.List[string]]::new()
for ($i = 1; $i -le $Iterations; $i++) {
    # adb/am instrument can return host exit 0 for an instrumentation FAIL.
    # Require BOTH the exact PASS summary and INSTRUMENTATION_CODE=-1.
    $out = @((RunQaInstrumentBounded) -split '\r?\n' | Where-Object { $_.Length -gt 0 })
    $hostExit = 0
    $result = @($out | Where-Object { $_ -match "^INSTRUMENTATION_RESULT: summary=" })
    $successCodes = @($out | Where-Object { $_ -match "^INSTRUMENTATION_CODE:\s*-1\s*$" })
    $summary = if ($result.Count -eq 1) { [string]$result[0] } else { "" }
    if ($hostExit -ne 0 -or $successCodes.Count -ne 1 -or
        $summary -notmatch "summary=PASS isolated=com\.lumora\.qa" -or
        $summary -notmatch "settingsImported=10 providersImported=1" -or
        $summary -notmatch "confirmationRequired=true checksumTamperRejected=true") {
        throw "QA backup run $i FAILED: hostExit=$hostExit codeCount=$($successCodes.Count) output=$($out -join ' | ')"
    }
    $summaries.Add($summary)
    Write-Output "qa_backup_restore run=$i $summary"
}
if (@($summaries | Select-Object -Unique).Count -ne 1) {
    throw "QA backup summaries differed across otherwise identical isolated runs."
}
Write-Output "SUMMARY PASS isolated=com.lumora.qa runs=$Iterations deterministic=true"
