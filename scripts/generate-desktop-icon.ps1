Add-Type -AssemblyName System.Drawing

$root = Resolve-Path (Join-Path $PSScriptRoot '..')
$outDir = Join-Path $root 'desktop\aio-scada-desktop\build-resources'
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

$size = 256
$bitmap = New-Object System.Drawing.Bitmap($size, $size)
$graphics = [System.Drawing.Graphics]::FromImage($bitmap)
$graphics.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$graphics.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::AntiAliasGridFit
$graphics.Clear([System.Drawing.ColorTranslator]::FromHtml('#14263D'))

$rect = New-Object System.Drawing.Rectangle(10, 10, 236, 236)
$fillBrush = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect, [System.Drawing.ColorTranslator]::FromHtml('#1E3A5F'), [System.Drawing.ColorTranslator]::FromHtml('#14263D'), 90)
$graphics.FillRectangle($fillBrush, $rect)

$gridPen = New-Object System.Drawing.Pen([System.Drawing.Color]::FromArgb(30, 255, 255, 255), 1)
for ($i = 0; $i -lt 6; $i++) {
  $x = 22 + ($i * 38)
  $graphics.DrawLine($gridPen, $x, 26, $x, 230)
}
for ($i = 0; $i -lt 6; $i++) {
  $y = 26 + ($i * 34)
  $graphics.DrawLine($gridPen, 22, $y, 230, $y)
}

$accentPen = New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#00C853'), 9)
$accentPen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
$accentPen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
$points = @(
  (New-Object System.Drawing.Point(28, 172)),
  (New-Object System.Drawing.Point(64, 172)),
  (New-Object System.Drawing.Point(88, 120)),
  (New-Object System.Drawing.Point(114, 120)),
  (New-Object System.Drawing.Point(142, 190)),
  (New-Object System.Drawing.Point(170, 76)),
  (New-Object System.Drawing.Point(202, 76)),
  (New-Object System.Drawing.Point(228, 138))
)
$graphics.DrawLines($accentPen, $points)

$framePen = New-Object System.Drawing.Pen([System.Drawing.ColorTranslator]::FromHtml('#00C853'), 4)
$graphics.DrawRectangle($framePen, 12, 12, 232, 232)

$fontLarge = New-Object System.Drawing.Font('Bahnschrift', 48, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$fontSmall = New-Object System.Drawing.Font('Bahnschrift', 18, [System.Drawing.FontStyle]::Bold, [System.Drawing.GraphicsUnit]::Pixel)
$whiteBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(245,245,245))
$mutedBrush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(140, 232, 238, 245))
$graphics.DrawString('AIO', $fontLarge, $whiteBrush, 28, 26)
$graphics.DrawString('SCADA', $fontSmall, $mutedBrush, 32, 80)

$pngPath = Join-Path $outDir 'icon.png'
$bitmap.Save($pngPath, [System.Drawing.Imaging.ImageFormat]::Png)

$ms = New-Object System.IO.MemoryStream
$bitmap.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
$pngBytes = $ms.ToArray()
$icoPath = Join-Path $outDir 'icon.ico'
$fs = [System.IO.File]::Open($icoPath, [System.IO.FileMode]::Create)
$bw = New-Object System.IO.BinaryWriter($fs)
$bw.Write([UInt16]0)
$bw.Write([UInt16]1)
$bw.Write([UInt16]1)
$bw.Write([byte]0)
$bw.Write([byte]0)
$bw.Write([byte]0)
$bw.Write([byte]0)
$bw.Write([UInt16]1)
$bw.Write([UInt16]32)
$bw.Write([UInt32]$pngBytes.Length)
$bw.Write([UInt32]22)
$bw.Write($pngBytes)
$bw.Flush()
$bw.Close()
$fs.Close()
$ms.Close()

$graphics.Dispose()
$bitmap.Dispose()
$fillBrush.Dispose()
$gridPen.Dispose()
$accentPen.Dispose()
$framePen.Dispose()
$fontLarge.Dispose()
$fontSmall.Dispose()
$whiteBrush.Dispose()
$mutedBrush.Dispose()

Write-Host "Icon files generated in $outDir"