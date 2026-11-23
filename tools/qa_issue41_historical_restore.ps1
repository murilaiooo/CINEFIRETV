param(
    [Parameter(Mandatory)]
    [string]$BackupPath
)

$ErrorActionPreference = 'Stop'
$serial = 'emulator-5554'
$package = 'com.lumora.migrationqa'
$repo = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$private = (Resolve-Path -LiteralPath (Join-Path $repo 'private')).Path
$source = Get-Item -LiteralPath $BackupPath
if ($source.PSIsContainer -or $source.Extension -ne '.json' -or
    !$source.FullName.StartsWith($private + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase) -or
    $source.Length -lt 1 -or $source.Length -gt 8388608) {
    throw 'Expected a local JSON export under the ignored private directory, up to 8 MiB.'
}

$hardware = (& adb -s $serial shell getprop ro.hardware | Out-String).Trim()
$api = (& adb -s $serial shell getprop ro.build.version.sdk | Out-String).Trim()
if ($hardware -ne 'ranchu' -or $api -ne '28') { throw 'Expected the Android 9 emulator.' }
foreach ($id in @($package, "$package.test")) {
    $installed = & adb -s $serial shell pm path $id
    if ($LASTEXITCODE -ne 0 -or $installed -notmatch '^package:') {
        throw "Missing dedicated migration APK $id."
    }
}

# Pipe original bytes directly into the debug UID. No shared-storage copy or terminal output.
$startInfo = [Diagnostics.ProcessStartInfo]::new()
$startInfo.FileName = (Get-Command adb -ErrorAction Stop).Source
$startInfo.Arguments = "-s $serial shell -T run-as $package sh -c 'umask 077; set -C; mkdir -p cache; cat > cache/issue41-restore-input.json'"
$startInfo.UseShellExecute = $false
$startInfo.RedirectStandardInput = $true
$process = [Diagnostics.Process]::Start($startInfo)
try {
    $stream = $source.OpenRead()
    try { $stream.CopyTo($process.StandardInput.BaseStream) } finally { $stream.Dispose() }
    $process.StandardInput.Close()
    if (!$process.WaitForExit(15000) -or $process.ExitCode -ne 0) {
        throw 'Could not stage the export in the isolated migration package.'
    }
} finally {
    if (!$process.HasExited) { $process.Kill() }
    $process.Dispose()
}

$output = & adb -s $serial shell am instrument -w -e testMode migrationbackup `
    "$package.test/com.lumora.qa.Issue20ViewStressInstrumentation" 2>&1
$note = @($output | Where-Object {
    $_ -match '^INSTRUMENTATION_RESULT: summary=(PASS|PARTIAL) isolated=com\.lumora\.migrationqa matched=[A-Za-z,]* mismatched=[A-Za-z,]* absent=[A-Za-z,]*$'
})
$code = @($output | Where-Object { $_ -match '^INSTRUMENTATION_CODE: -1$' })
if ($LASTEXITCODE -ne 0 -or $note.Count -ne 1 -or $code.Count -ne 1) {
    throw 'Isolated restore did not report a valid result. Check the test APK and inspect diagnostics privately.'
}
$note[0]
