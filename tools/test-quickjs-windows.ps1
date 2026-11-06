# Run all Windows JVM tests with real QuickJS execution (no skipped plugin tests).
# Keeps downloaded toolchains and compiled native binaries inside this project's private/ folder.
[CmdletBinding()]
param([switch]$SkipNativeBuild)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$toolchainRoot = Join-Path $projectRoot 'private\build-toolchain'
$source = Join-Path $toolchainRoot 'quickjs-wrapper'
$build = Join-Path $toolchainRoot 'quickjs-windows-zig'
$nativeDll = Join-Path $build 'libquickjs-java-wrapper.dll'
$upstreamCommit = 'c5f5027aafe754108fcb4af12e183a7633c39e85'
$zigVersion = '0.14.1'
$zigZip = Join-Path $toolchainRoot "zig-$zigVersion.zip"
$zig = Join-Path $toolchainRoot "zig-toolchain\zig-x86_64-windows-$zigVersion\zig.exe"
$zigSha256 = '554f5378228923ffd558eac35e21af020c73789d87afeabf4bfd16f2e6feed2c'

$knownJdk17 = Join-Path $projectRoot 'private\audit\2026-11-06-tv-release\build-toolchain\microsoft-jdk17\jdk-17.0.21.0.2+1'
if (Test-Path (Join-Path $knownJdk17 'bin\java.exe')) { $env:JAVA_HOME = $knownJdk17 }
if (-not $env:JAVA_HOME -or -not (Test-Path (Join-Path $env:JAVA_HOME 'include\jni.h'))) {
    throw 'JDK 17 is required. Set JAVA_HOME to a JDK 17 installation first.'
}
$env:PATH = "$(Join-Path $env:JAVA_HOME 'bin');$env:PATH"

if (-not $SkipNativeBuild) {
    New-Item -ItemType Directory -Path $toolchainRoot -Force | Out-Null
    if (-not (Test-Path $zig)) {
        if (-not (Test-Path $zigZip) -or (Get-FileHash $zigZip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $zigSha256) {
            $url = "https://ziglang.org/download/$zigVersion/zig-x86_64-windows-$zigVersion.zip"
            & curl.exe --fail --location --retry 3 --output $zigZip $url
            if ($LASTEXITCODE -ne 0) { throw 'Failed to download the pinned Zig compiler.' }
        }
        if ((Get-FileHash $zigZip -Algorithm SHA256).Hash.ToLowerInvariant() -ne $zigSha256) {
            throw 'Zig toolchain SHA-256 mismatch. Refusing to extract.'
        }
        $extractTo = Join-Path $toolchainRoot 'zig-toolchain'
        $sevenZip = 'C:\Program Files\7-Zip\7z.exe'
        if (Test-Path $sevenZip) {
            & $sevenZip x $zigZip "-o$extractTo" -aoa -y -bso0 -bsp0 -bse1
            if ($LASTEXITCODE -ne 0) { throw 'Zig extraction failed.' }
        } else {
            Expand-Archive -LiteralPath $zigZip -DestinationPath $extractTo -Force
        }
    }
    if (-not (Test-Path $zig)) { throw 'Pinned Zig compiler is missing after extraction.' }

    $vswhere = 'C:\Program Files (x86)\Microsoft Visual Studio\Installer\vswhere.exe'
    if (-not (Test-Path $vswhere)) { throw 'Visual Studio 2022 Build Tools with CMake/Ninja is required.' }
    $vsRoot = (& $vswhere -all -products '*' -property installationPath | Select-Object -First 1)
    if (-not $vsRoot) { $vsRoot = 'C:\Program Files (x86)\Microsoft Visual Studio\2022\BuildTools' }
    $cmake = Join-Path $vsRoot 'Common7\IDE\CommonExtensions\Microsoft\CMake\CMake\bin\cmake.exe'
    $ninja = Join-Path $vsRoot 'Common7\IDE\CommonExtensions\Microsoft\CMake\Ninja\ninja.exe'
    if (-not (Test-Path $cmake) -or -not (Test-Path $ninja)) { throw 'CMake/Ninja was not found in Visual Studio Build Tools.' }

    if (-not (Test-Path (Join-Path $source '.git'))) {
        & git clone --recursive https://github.com/HarlonWang/quickjs-wrapper.git $source
        if ($LASTEXITCODE -ne 0) { throw 'Cannot clone QuickJS wrapper source.' }
    }
    & git -C $source checkout --detach $upstreamCommit
    if ($LASTEXITCODE -ne 0) { throw 'Cannot checkout the pinned QuickJS wrapper revision.' }
    & git -C $source submodule update --init --recursive
    if ($LASTEXITCODE -ne 0) { throw 'Cannot initialize the pinned QuickJS submodule.' }

    & $cmake -S (Join-Path $source 'wrapper-java\src\main') -B $build -G Ninja "-DCMAKE_MAKE_PROGRAM=$ninja" "-DCMAKE_C_COMPILER=$zig" '-DCMAKE_C_COMPILER_ARG1=cc' "-DCMAKE_CXX_COMPILER=$zig" '-DCMAKE_CXX_COMPILER_ARG1=c++' "-DCMAKE_C_FLAGS=-I$env:JAVA_HOME/include/win32" "-DCMAKE_CXX_FLAGS=-I$env:JAVA_HOME/include/win32" '-DCMAKE_BUILD_TYPE=Release'
    if ($LASTEXITCODE -ne 0) { throw 'QuickJS JNI CMake configuration failed.' }
    & $cmake --build $build --target quickjs-java-wrapper --parallel 2
    if ($LASTEXITCODE -ne 0) { throw 'QuickJS JNI native build failed.' }
}

if (-not (Test-Path $nativeDll)) { throw "QuickJS JNI DLL not found: $nativeDll" }
Write-Host "QuickJS JNI: $nativeDll"
Push-Location $projectRoot
try {
    & '.\gradlew.bat' "-Dtest.quickjs.so=$nativeDll" ':app:testDebugUnitTest' '--offline' '--console=plain' '--no-daemon' '--max-workers=1' '-Pkotlin.compiler.execution.strategy=in-process'
    if ($LASTEXITCODE -ne 0) { throw "Gradle unit tests failed (exit code $LASTEXITCODE)." }
} finally { Pop-Location }
Write-Host 'All local Android JVM unit tests passed with real QuickJS.'