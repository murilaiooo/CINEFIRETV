param(
    [string]$Adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
)
$ErrorActionPreference = 'Stop'
$serial = 'emulator-5554'
if ((& $Adb -s $serial shell getprop ro.hardware).Trim() -ne 'ranchu' -or
    (& $Adb -s $serial shell getprop ro.build.version.sdk).Trim() -ne '28') {
    throw 'Requires the isolated Android 9 ranchu emulator.'
}
if ((& $Adb -s $serial shell pm path com.lumora.debug) -notmatch 'package:') {
    throw 'Install the debug app first. Never install to the production package.'
}
Set-Location (Split-Path $PSScriptRoot)
$dir = 'private/qa/issue49-fixture'
New-Item -ItemType Directory -Force "$dir/hls" | Out-Null
$utf8 = [Text.UTF8Encoding]::new($false)
function WriteFixture($name, $text) {
    [IO.File]::WriteAllText((Join-Path (Get-Location) "$dir/$name"), $text, $utf8)
}
function EncodeFixture {
    & ffmpeg -hide_banner -loglevel error -y @args
    if ($LASTEXITCODE -ne 0) { throw 'FFmpeg fixture generation failed.' }
}
$lf = [char]10
$srt = "1$lf" + "00:00:00,000 --> 00:01:20,000$lf" + "QA PORTUGUES$lf"
WriteFixture 'pt.srt' $srt
WriteFixture 'en.srt' ($srt.Replace('PORTUGUES', 'ENGLISH'))
WriteFixture 'en.vtt' ("WEBVTT$lf$lf" + "00:00:00.000 --> 00:01:20.000$lf" + "QA EXTERNAL ENGLISH$lf")
WriteFixture 'broken.mkv' 'This is deliberately not a valid media container.'
EncodeFixture -f lavfi -i 'testsrc2=size=640x360:rate=24' -f lavfi -i 'sine=frequency=440:sample_rate=48000' -f lavfi -i 'sine=frequency=660:sample_rate=48000' -i "$dir/pt.srt" -i "$dir/en.srt" -map 0:v -map 1:a -map 2:a -map 3:s -map 4:s -c:v libx264 -preset ultrafast -pix_fmt yuv420p -c:a aac -c:s srt -metadata:s:a:0 language=eng -metadata:s:a:1 language=por -metadata:s:s:0 language=por -metadata:s:s:1 language=eng -disposition:s:0 0 -disposition:s:1 0 -t 80 "$dir/english.mkv"
EncodeFixture -i "$dir/english.mkv" -map 0:v -map 0:a:1 -map 0:s -c copy "$dir/dub.mkv"
EncodeFixture -i "$dir/english.mkv" -map 0:v -map 0:a:0 -map 0:s:0 -c copy "$dir/noenglish.mkv"
foreach ($res in @('320x180', '640x360')) {
    $height = $res.Split('x')[1]
    EncodeFixture -i "$dir/english.mkv" -t 24 -map 0:v -map 0:a:0 -vf "scale=$res" -c:v libx264 -preset ultrafast -pix_fmt yuv420p -g 48 -sc_threshold 0 -c:a aac -f hls -hls_time 2 -hls_playlist_type vod "$dir/hls/$height.m3u8"
}
WriteFixture 'hls/master.m3u8' (@(
    '#EXTM3U',
    '#EXT-X-VERSION:3',
    '#EXT-X-STREAM-INF:BANDWIDTH=500000,RESOLUTION=320x180,CODECS="avc1.42c00d,mp4a.40.2"',
    '180.m3u8',
    '#EXT-X-STREAM-INF:BANDWIDTH=1500000,RESOLUTION=640x360,CODECS="avc1.42c01e,mp4a.40.2"',
    '360.m3u8'
) -join $lf)
$target = '/sdcard/Android/data/com.lumora.debug/files/issue49'
& $Adb -s $serial shell mkdir -p $target
if ($LASTEXITCODE -ne 0) { throw 'Fixture directory failed.' }
foreach ($file in @('english.mkv','dub.mkv','noenglish.mkv','broken.mkv','en.vtt')) {
    & $Adb -s $serial push "$dir/$file" "$target/$file"
    if ($LASTEXITCODE -ne 0) { throw 'Fixture push failed.' }
}
& $Adb -s $serial push "$dir/hls" "$target/"
if ($LASTEXITCODE -ne 0) { throw 'HLS fixture push failed.' }
Write-Output 'Synthetic fixtures ready in the debug app sandbox.'
