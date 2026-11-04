# Copyright (c) 2026 Lumora (LumoraPlayer) - original work, noncommercial licence.
# Original CINEFIRETV vector-derived Android raster assets. Run in Windows PowerShell.
param([string]$ProjectRoot = (Split-Path $PSScriptRoot -Parent))
Add-Type -AssemblyName System.Drawing
$script:bg = [System.Drawing.Color]::FromArgb(255,16,23,37)
$script:blue = [System.Drawing.Color]::FromArgb(255,152,175,255)
$script:white = [System.Drawing.Color]::FromArgb(255,245,247,253)
$script:scaleMap = @{
    'mdpi' = 1.0
    'hdpi' = 1.5
    'xhdpi' = 2.0
    'xxhdpi' = 3.0
    'xxxhdpi' = 4.0
}
function New-Canvas([int]$width,[int]$height) {
    return [System.Drawing.Bitmap]::new($width,$height,[System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
}
function New-Graphics([System.Drawing.Bitmap]$bitmap) {
    $g = [System.Drawing.Graphics]::FromImage($bitmap)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
    $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
    $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
    $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
    return $g
}
function Draw-Mark([System.Drawing.Graphics]$g,[single]$x,[single]$y,[single]$size) {
    $saved = $g.Save()
    $g.TranslateTransform($x,$y)
    $g.ScaleTransform($size / 100.0,$size / 100.0)
    $pen = [System.Drawing.Pen]::new($script:blue,12)
    $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
    $pen.LineJoin = [System.Drawing.Drawing2D.LineJoin]::Round
    $path = [System.Drawing.Drawing2D.GraphicsPath]::new()
    $path.AddBezier(75,29,62,18,47,18,35,28)
    $path.AddBezier(35,28,24,37,20,45,20,51)
    $path.AddBezier(20,51,20,65,33,81,48,82)
    $path.AddBezier(48,82,60,84,69,78,75,71)
    $g.DrawPath($pen,$path)
    $light = [System.Drawing.SolidBrush]::new($script:white)
    $points = [System.Drawing.PointF[]]@(
        [System.Drawing.PointF]::new(48,40),
        [System.Drawing.PointF]::new(70,52),
        [System.Drawing.PointF]::new(48,64))
    $g.FillPolygon($light,$points)
    $light.Dispose()
    $path.Dispose()
    $pen.Dispose()
    $g.Restore($saved)
}
function Render-Icon([bool]$round) {
    $bmp = New-Canvas 512 512
    $g = New-Graphics $bmp
    $g.Clear([System.Drawing.Color]::Transparent)
    $bgBrush = [System.Drawing.SolidBrush]::new($script:bg)
    if ($round) { $g.FillEllipse($bgBrush,8,8,496,496) }
    else { $g.FillRectangle($bgBrush,0,0,512,512) }
    Draw-Mark $g 16 16 480
    $bgBrush.Dispose()
    $g.Dispose()
    return $bmp
}
function Render-Banner() {
    $bmp = New-Canvas 1280 720
    $g = New-Graphics $bmp
    $g.Clear($script:bg)
    Draw-Mark $g 102 218 295
    $face = [System.Drawing.Font]::new('Segoe UI',94,[System.Drawing.FontStyle]::Bold,[System.Drawing.GraphicsUnit]::Pixel)
    $ink = [System.Drawing.SolidBrush]::new($script:white)
    $g.DrawString('CINEFIRETV',$face,$ink,372,292)
    $face.Dispose()
    $ink.Dispose()
    $g.Dispose()
    return $bmp
}
function Save-Scaled([System.Drawing.Bitmap]$source,[string]$output,[int]$width,[int]$height) {
    $dest = New-Canvas $width $height
    $g = New-Graphics $dest
    $g.Clear([System.Drawing.Color]::Transparent)
    $g.DrawImage($source,0,0,$width,$height)
    $g.Dispose()
    $dest.Save($output,[System.Drawing.Imaging.ImageFormat]::Png)
    $dest.Dispose()
}
$icon = Render-Icon $false
$roundIcon = Render-Icon $true
$banner = Render-Banner
foreach ($density in $script:scaleMap.Keys) {
    $scale = [double]$script:scaleMap[$density]
    $out = Join-Path $ProjectRoot ('app\src\main\res\mipmap-' + $density)
    if (-not (Test-Path $out)) { New-Item -Path $out -ItemType Directory -Force | Out-Null }
    $iconSize = [int][Math]::Round(48 * $scale)
    Save-Scaled $icon (Join-Path $out 'ic_launcher.png') $iconSize $iconSize
    Save-Scaled $roundIcon (Join-Path $out 'ic_launcher_round.png') $iconSize $iconSize
    Save-Scaled $banner (Join-Path $out 'banner_tv.png') ([int][Math]::Round(320*$scale)) ([int][Math]::Round(180*$scale))
}
$icon.Dispose()
$roundIcon.Dispose()
$banner.Dispose()
Write-Output 'Created CINEFIRETV icons and Leanback banners at mdpi through xxxhdpi.'
