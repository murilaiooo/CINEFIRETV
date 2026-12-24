@echo off
setlocal
cd /d "%~dp0.."
set "BUNDLED_JDK=%CD%\private\build-toolchain\microsoft-jdk17\jdk-17.0.21.0.2+1"
if exist "%BUNDLED_JDK%\bin\java.exe" set "JAVA_HOME=%BUNDLED_JDK%"
if not exist "%JAVA_HOME%\bin\java.exe" (
  echo ERROR: A working JDK 17 must be available via JAVA_HOME or private/build-toolchain.
  exit /b 2
)
set "PATH=%JAVA_HOME%\bin;%PATH%"
rem Stable Windows build profile verified with Android 9 / Fire OS 7 release 5821.
rem Retain a 3 GB heap for R8/Kotlin. Lower values failed release compilation.
set "JAVA_TOOL_OPTIONS=-XX:+UseParallelGC -XX:ActiveProcessorCount=2 -XX:UseAVX=0"
call "%CD%\gradlew.bat" --no-daemon --max-workers=1 -Dorg.gradle.parallel=false -Dorg.gradle.jvmargs="-Xmx3072m -XX:MaxMetaspaceSize=768m -XX:+UseParallelGC -XX:+HeapDumpOnOutOfMemoryError -Dfile.encoding=UTF-8" -Pkotlin.compiler.execution.strategy=in-process :app:testDebugUnitTest :app:assembleRelease
exit /b %errorlevel%
