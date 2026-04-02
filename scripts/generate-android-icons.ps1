Add-Type -AssemblyName System.Drawing

function New-IconBitmap {
  param(
    [string]$Mode,
    [int]$Size = 1024,
    [bool]$TransparentBackground = $false
  )

  $bitmap = New-Object System.Drawing.Bitmap($Size, $Size)
  $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
  $graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
  $graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit

  if ($TransparentBackground) {
    $graphics.Clear([System.Drawing.Color]::Transparent)
  } else {
    $graphics.Clear([System.Drawing.ColorTranslator]::FromHtml('#14263D'))
    $rect = New-Object System.Drawing.Rectangle(0, 0, $Size, $Size)
    $fill = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect, [System.Drawing.ColorTranslator]::FromHtml('#1E3A5F'), [System.Drawing.ColorTranslator]::FromHtml('#14263D'), 90)
    $graphics.FillRectangle($fill, $rect)
    $fill.Dispose()
  }

  $gridPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(28, 255, 255, 255), [Math]::Max(2, $Size * 0.004))
  for ($i = 1; $i -le 5; $i++) {
    $x = [int]($Size * (0.14 + ($i * 0.14)))
    $graphics.DrawLine($gridPen, $x, [int]($Size * 0.12), $x, [int]($Size * 0.88))
    $y = [int]($Size * (0.12 + ($i * 0.14)))
    $graphics.DrawLine($gridPen, [int]($Size * 0.12), $y, [int]($Size * 0.88), $y)
  }

  $framePen = New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#00C853'), [Math]::Max(10, $Size * 0.018))
  $frameInset = [int]($Size * 0.06)
  $frameSize = $Size - ($frameInset * 2)
  $graphics.DrawRectangle($framePen, $frameInset, $frameInset, $frameSize, $frameSize)

  $fontLarge = New-Object System.Drawing.Font('Bahnschrift', [Math]::Round($Size * 0.25), [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
  $fontSmall = New-Object System.Drawing.Font('Bahnschrift', [Math]::Round($Size * 0.095), [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
  $whiteBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(245,245,245))
  $mutedBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(170, 232, 238, 245))
  $accentPen = New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#00C853'), [Math]::Max(16, $Size * 0.035))
  $accentPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
  $accentPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
  $axisPen = New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#00C853'), [Math]::Max(12, $Size * 0.022))
  $axisPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
  $axisPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round

  $graphics.DrawString('AIO', $fontLarge, $whiteBrush, [int]($Size * 0.12), [int]($Size * 0.10))

  if ($Mode -eq 'analog') {
    $graphics.DrawString('ANALOG', $fontSmall, $mutedBrush, [int]($Size * 0.14), [int]($Size * 0.32))
    $points = @(
      (New-Object System.Drawing.Point([int]($Size * 0.12), [int]($Size * 0.72))),
      (New-Object System.Drawing.Point([int]($Size * 0.28), [int]($Size * 0.72))),
      (New-Object System.Drawing.Point([int]($Size * 0.40), [int]($Size * 0.48))),
      (New-Object System.Drawing.Point([int]($Size * 0.52), [int]($Size * 0.48))),
      (New-Object System.Drawing.Point([int]($Size * 0.63), [int]($Size * 0.80))),
      (New-Object System.Drawing.Point([int]($Size * 0.77), [int]($Size * 0.32))),
      (New-Object System.Drawing.Point([int]($Size * 0.88), [int]($Size * 0.58)))
    )
    $graphics.DrawLines($accentPen, $points)
  } else {
    $graphics.DrawString('PLOT', $fontSmall, $mutedBrush, [int]($Size * 0.14), [int]($Size * 0.32))
    $left = [int]($Size * 0.18)
    $bottom = [int]($Size * 0.80)
    $right = [int]($Size * 0.84)
    $top = [int]($Size * 0.38)
    $graphics.DrawLine($axisPen, $left, $top, $left, $bottom)
    $graphics.DrawLine($axisPen, $left, $bottom, $right, $bottom)
    $points = @(
      (New-Object System.Drawing.Point([int]($Size * 0.24), [int]($Size * 0.70))),
      (New-Object System.Drawing.Point([int]($Size * 0.40), [int]($Size * 0.60))),
      (New-Object System.Drawing.Point([int]($Size * 0.52), [int]($Size * 0.66))),
      (New-Object System.Drawing.Point([int]($Size * 0.66), [int]($Size * 0.46))),
      (New-Object System.Drawing.Point([int]($Size * 0.80), [int]($Size * 0.40)))
    )
    $graphics.DrawLines($accentPen, $points)
    foreach ($point in $points) {
      $brush = New-Object System.Drawing.SolidBrush([System.Drawing.ColorTranslator]::FromHtml('#00C853'))
      $radius = [Math]::Max(12, [int]($Size * 0.02))
      $graphics.FillEllipse($brush, $point.X - $radius, $point.Y - $radius, $radius * 2, $radius * 2)
      $brush.Dispose()
    }
  }

  $gridPen.Dispose()
  $framePen.Dispose()
  $fontLarge.Dispose()
  $fontSmall.Dispose()
  $whiteBrush.Dispose()
  $mutedBrush.Dispose()
  $accentPen.Dispose()
  $axisPen.Dispose()
  $graphics.Dispose()
  return $bitmap
}

function Save-Png {
  param([System.Drawing.Bitmap]$Bitmap, [string]$Path)
  $directory = Split-Path -Parent $Path
  New-Item -ItemType Directory -Force -Path $directory | Out-Null
  $Bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
}

function Save-ScaledPngs {
  param(
    [System.Drawing.Bitmap]$Bitmap,
    [string]$BasePath,
    [string]$FileName
  )
  $sizes = @{
    'mipmap-mdpi' = 48
    'mipmap-hdpi' = 72
    'mipmap-xhdpi' = 96
    'mipmap-xxhdpi' = 144
    'mipmap-xxxhdpi' = 192
  }
  foreach ($entry in $sizes.GetEnumerator()) {
    $scaled = New-Object System.Drawing.Bitmap($Bitmap, (New-Object System.Drawing.Size($entry.Value, $entry.Value)))
    Save-Png -Bitmap $scaled -Path (Join-Path $BasePath ($entry.Key + '\\' + $FileName))
    $scaled.Dispose()
  }
}

function Write-LauncherResources {
  param(
    [string]$AppPath,
    [string]$BackgroundColor
  )
  $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
  $mipmapAny = Join-Path $AppPath 'src\main\res\mipmap-anydpi-v26'
  $values = Join-Path $AppPath 'src\main\res\values'
  New-Item -ItemType Directory -Force -Path $mipmapAny | Out-Null
  New-Item -ItemType Directory -Force -Path (Join-Path $AppPath 'src\main\res\drawable-nodpi') | Out-Null

  $launcherXml = @"
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
"@
  [System.IO.File]::WriteAllText((Join-Path $mipmapAny 'ic_launcher.xml'), $launcherXml, $utf8NoBom)
  [System.IO.File]::WriteAllText((Join-Path $mipmapAny 'ic_launcher_round.xml'), $launcherXml, $utf8NoBom)

  $colorsXml = @"
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">$BackgroundColor</color>
</resources>
"@
  [System.IO.File]::WriteAllText((Join-Path $values 'ic_launcher_colors.xml'), $colorsXml, $utf8NoBom)
}

$root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$analogApp = Join-Path $root 'android\app-analog'
$plotApp = Join-Path $root 'android\app-plot'

$analogForeground = New-IconBitmap -Mode 'analog' -Size 432 -TransparentBackground $true
$analogLegacy = New-IconBitmap -Mode 'analog' -Size 1024 -TransparentBackground $false
Save-Png -Bitmap $analogForeground -Path (Join-Path $analogApp 'src\main\res\drawable-nodpi\ic_launcher_foreground.png')
Save-ScaledPngs -Bitmap $analogLegacy -BasePath (Join-Path $analogApp 'src\main\res') -FileName 'ic_launcher.png'
Save-ScaledPngs -Bitmap $analogLegacy -BasePath (Join-Path $analogApp 'src\main\res') -FileName 'ic_launcher_round.png'
Write-LauncherResources -AppPath $analogApp -BackgroundColor '#14263D'
$analogForeground.Dispose()
$analogLegacy.Dispose()

$plotForeground = New-IconBitmap -Mode 'plot' -Size 432 -TransparentBackground $true
$plotLegacy = New-IconBitmap -Mode 'plot' -Size 1024 -TransparentBackground $false
Save-Png -Bitmap $plotForeground -Path (Join-Path $plotApp 'src\main\res\drawable-nodpi\ic_launcher_foreground.png')
Save-ScaledPngs -Bitmap $plotLegacy -BasePath (Join-Path $plotApp 'src\main\res') -FileName 'ic_launcher.png'
Save-ScaledPngs -Bitmap $plotLegacy -BasePath (Join-Path $plotApp 'src\main\res') -FileName 'ic_launcher_round.png'
Write-LauncherResources -AppPath $plotApp -BackgroundColor '#14263D'
$plotForeground.Dispose()
$plotLegacy.Dispose()

Write-Host 'Android launcher icon sets generated.'