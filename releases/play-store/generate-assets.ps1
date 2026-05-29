Add-Type -AssemblyName System.Drawing

$ErrorActionPreference = "Stop"

function Get-Color {
  param([string]$Hex)
  [System.Drawing.ColorTranslator]::FromHtml($Hex)
}

function New-Brush {
  param([string]$Hex)
  [System.Drawing.SolidBrush]::new((Get-Color $Hex))
}

function New-Font {
  param(
    [single]$Size,
    [System.Drawing.FontStyle]$Style = [System.Drawing.FontStyle]::Regular,
    [string]$Name = "Segoe UI"
  )
  [System.Drawing.Font]::new($Name, $Size, $Style, [System.Drawing.GraphicsUnit]::Pixel)
}

function New-RoundRect {
  param([single]$X, [single]$Y, [single]$W, [single]$H, [single]$R)
  $path = [System.Drawing.Drawing2D.GraphicsPath]::new()
  $d = $R * 2
  $path.AddArc($X, $Y, $d, $d, 180, 90)
  $path.AddArc($X + $W - $d, $Y, $d, $d, 270, 90)
  $path.AddArc($X + $W - $d, $Y + $H - $d, $d, $d, 0, 90)
  $path.AddArc($X, $Y + $H - $d, $d, $d, 90, 90)
  $path.CloseFigure()
  $path
}

function Fill-RoundRect {
  param($G, [string]$Hex, [single]$X, [single]$Y, [single]$W, [single]$H, [single]$R)
  $brush = New-Brush $Hex
  if ($R -le 0) {
    $G.FillRectangle($brush, $X, $Y, $W, $H)
    $brush.Dispose()
    return
  }
  $path = New-RoundRect $X $Y $W $H $R
  $G.FillPath($brush, $path)
  $path.Dispose()
  $brush.Dispose()
}

function Stroke-RoundRect {
  param($G, [string]$Hex, [single]$Width, [single]$X, [single]$Y, [single]$W, [single]$H, [single]$R)
  $pen = [System.Drawing.Pen]::new((Get-Color $Hex), $Width)
  if ($R -le 0) {
    $G.DrawRectangle($pen, $X, $Y, $W, $H)
    $pen.Dispose()
    return
  }
  $path = New-RoundRect $X $Y $W $H $R
  $G.DrawPath($pen, $path)
  $path.Dispose()
  $pen.Dispose()
}

function Draw-Text {
  param(
    $G,
    [string]$Text,
    [single]$Size,
    [string]$Color,
    [single]$X,
    [single]$Y,
    [single]$W,
    [single]$H,
    [System.Drawing.FontStyle]$Style = [System.Drawing.FontStyle]::Regular,
    [string]$FontName = "Segoe UI"
  )
  $font = New-Font $Size $Style $FontName
  $brush = New-Brush $Color
  $rect = [System.Drawing.RectangleF]::new($X, $Y, $W, $H)
  $format = [System.Drawing.StringFormat]::new()
  $format.Trimming = [System.Drawing.StringTrimming]::EllipsisWord
  $G.DrawString($Text, $font, $brush, $rect, $format)
  $format.Dispose()
  $brush.Dispose()
  $font.Dispose()
}

function Draw-ImageContain {
  param($G, $Image, [single]$X, [single]$Y, [single]$W, [single]$H)
  $ratio = [Math]::Min($W / $Image.Width, $H / $Image.Height)
  $dw = [single]($Image.Width * $ratio)
  $dh = [single]($Image.Height * $ratio)
  $dx = [single]($X + (($W - $dw) / 2))
  $dy = [single]($Y + (($H - $dh) / 2))
  $rect = [System.Drawing.RectangleF]::new($dx, $dy, $dw, $dh)
  $G.DrawImage($Image, $rect)
}

function New-Canvas {
  param([int]$W, [int]$H, [string]$Top = "#15364D", [string]$Bottom = "#0D1724")
  $bitmap = [System.Drawing.Bitmap]::new($W, $H, [System.Drawing.Imaging.PixelFormat]::Format24bppRgb)
  $g = [System.Drawing.Graphics]::FromImage($bitmap)
  $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
  $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
  $g.TextRenderingHint = [System.Drawing.Text.TextRenderingHint]::ClearTypeGridFit
  $rect = [System.Drawing.Rectangle]::new(0, 0, $W, $H)
  $brush = [System.Drawing.Drawing2D.LinearGradientBrush]::new($rect, (Get-Color $Top), (Get-Color $Bottom), 90)
  $g.FillRectangle($brush, $rect)
  $brush.Dispose()
  @{ Bitmap = $bitmap; Graphics = $g }
}

function Save-Canvas {
  param($Canvas, [string]$Path)
  $dir = Split-Path -Parent $Path
  New-Item -ItemType Directory -Force -Path $dir | Out-Null
  $Canvas.Graphics.Dispose()
  $Canvas.Bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
  $Canvas.Bitmap.Dispose()
}

function Save-AppIcon512 {
  param([string]$SourcePath, [string]$Path)
  $dir = Split-Path -Parent $Path
  New-Item -ItemType Directory -Force -Path $dir | Out-Null

  $source = [System.Drawing.Image]::FromFile($SourcePath)
  try {
    $bitmap = [System.Drawing.Bitmap]::new(512, 512, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    try {
      $g = [System.Drawing.Graphics]::FromImage($bitmap)
      try {
        $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
        $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $g.Clear([System.Drawing.Color]::Transparent)
        Draw-ImageContain $g $source 0 0 512 512
      } finally {
        $g.Dispose()
      }
      $bitmap.Save($Path, [System.Drawing.Imaging.ImageFormat]::Png)
    } finally {
      $bitmap.Dispose()
    }
  } finally {
    $source.Dispose()
  }
}

function Draw-Chip {
  param($G, [string]$Text, [single]$X, [single]$Y, [single]$W)
  Fill-RoundRect $G "#183C56" $X $Y $W 44 12
  Stroke-RoundRect $G "#20C7CC" 2 $X $Y $W 44 12
  Draw-Text $G $Text 22 "#E8EEF5" ($X + 16) ($Y + 7) ($W - 32) 30 ([System.Drawing.FontStyle]::Bold)
}

function Draw-MiniValue {
  param($G, [single]$X, [single]$Y, [single]$W, [single]$H)
  Fill-RoundRect $G "#11283B" $X $Y $W $H 18
  Stroke-RoundRect $G "#2B4562" 2 $X $Y $W $H 18
  Draw-Text $G "Leitura atual" 24 "#B8C9D6" ($X + 26) ($Y + 22) ($W - 52) 34 ([System.Drawing.FontStyle]::Bold)
  Fill-RoundRect $G "#05090E" ($X + 26) ($Y + 68) ($W - 52) 52 12
  Draw-Text $G "2,413 V" 38 "#98F5B6" ($X + 42) ($Y + 72) ($W - 84) 46 ([System.Drawing.FontStyle]::Bold) "Consolas"
}

function Draw-Header {
  param($G, [string]$Title, [string]$Subtitle)
  Fill-RoundRect $G "#17364E" 0 0 1080 230 0
  Draw-Text $G "AIO" 64 "#E8EEF5" 60 54 250 80 ([System.Drawing.FontStyle]::Bold)
  Draw-Text $G $Title 34 "#20C7CC" 62 128 500 48 ([System.Drawing.FontStyle]::Bold)
  Draw-Text $G $Subtitle 25 "#B8C9D6" 62 172 760 42
  Fill-RoundRect $G "#00C853" 60 208 960 6 3
}

function Draw-Card {
  param($G, [single]$X, [single]$Y, [single]$W, [single]$H, [string]$Title, [string]$Body, [string]$Accent = "#20C7CC")
  Fill-RoundRect $G "#11283B" $X $Y $W $H 18
  Stroke-RoundRect $G "#2B4562" 2 $X $Y $W $H 18
  Draw-Text $G $Title 26 $Accent ($X + 28) ($Y + 22) ($W - 56) 42 ([System.Drawing.FontStyle]::Bold)
  Draw-Text $G $Body 24 "#E8EEF5" ($X + 28) ($Y + 74) ($W - 56) ($H - 92)
}

function Draw-ValueCard {
  param($G, [single]$X, [single]$Y, [single]$W, [single]$H, [string]$Label, [string]$Value, [string]$Unit)
  Fill-RoundRect $G "#102033" $X $Y $W $H 18
  Stroke-RoundRect $G "#2B4562" 2 $X $Y $W $H 18
  Draw-Text $G $Label 25 "#B8C9D6" ($X + 28) ($Y + 24) ($W - 56) 36 ([System.Drawing.FontStyle]::Bold)
  Fill-RoundRect $G "#05090E" ($X + 28) ($Y + 78) ($W - 56) ($H - 110) 12
  Draw-Text $G $Value 72 "#98F5B6" ($X + 52) ($Y + 108) ($W - 180) 95 ([System.Drawing.FontStyle]::Regular) "Consolas"
  Draw-Text $G $Unit 38 "#98F5B6" ($X + $W - 150) ($Y + 144) 100 48 ([System.Drawing.FontStyle]::Bold)
}

function Draw-Chart {
  param($G, [single]$X, [single]$Y, [single]$W, [single]$H)
  Fill-RoundRect $G "#06111D" $X $Y $W $H 18
  Stroke-RoundRect $G "#2B4562" 2 $X $Y $W $H 18
  $gridPen = [System.Drawing.Pen]::new((Get-Color "#2B4562"), 2)
  for ($i = 1; $i -lt 5; $i++) {
    $gx = $X + (($W * $i) / 5)
    $gy = $Y + (($H * $i) / 5)
    $G.DrawLine($gridPen, $gx, $Y + 24, $gx, $Y + $H - 32)
    $G.DrawLine($gridPen, $X + 24, $gy, $X + $W - 24, $gy)
  }
  $gridPen.Dispose()
  $points = @(
    [System.Drawing.PointF]::new($X + ($W * 0.08), $Y + ($H * 0.76)),
    [System.Drawing.PointF]::new($X + ($W * 0.22), $Y + ($H * 0.58)),
    [System.Drawing.PointF]::new($X + ($W * 0.36), $Y + ($H * 0.66)),
    [System.Drawing.PointF]::new($X + ($W * 0.50), $Y + ($H * 0.43)),
    [System.Drawing.PointF]::new($X + ($W * 0.66), $Y + ($H * 0.50)),
    [System.Drawing.PointF]::new($X + ($W * 0.82), $Y + ($H * 0.29)),
    [System.Drawing.PointF]::new($X + ($W * 0.94), $Y + ($H * 0.36))
  )
  $pen = [System.Drawing.Pen]::new((Get-Color "#00C853"), 6)
  $pen.StartCap = [System.Drawing.Drawing2D.LineCap]::Round
  $pen.EndCap = [System.Drawing.Drawing2D.LineCap]::Round
  $G.DrawLines($pen, $points)
  $pen.Dispose()
  foreach ($p in $points) {
    $brush = New-Brush "#00C853"
    $G.FillEllipse($brush, $p.X - 9, $p.Y - 9, 18, 18)
    $brush.Dispose()
  }
}

function New-FeatureGraphic {
  param([string]$Path, [string]$App, [string]$Subtitle, [string[]]$Chips, [string]$Mode, $Logo)
  $c = New-Canvas 1024 500 "#1B6A78" "#11283B"
  $g = $c.Graphics
  Fill-RoundRect $g "#102033" 46 56 242 242 26
  Draw-ImageContain $g $Logo 72 78 190 190
  Draw-Text $g $App 66 "#E8EEF5" 330 78 610 82 ([System.Drawing.FontStyle]::Bold)
  Draw-Text $g $Subtitle 32 "#B8C9D6" 334 158 610 56
  $x = 334
  $y = 250
  foreach ($chip in $Chips) {
    $w = [Math]::Max(180, $chip.Length * 18 + 64)
    if (($x + $w) -gt 940) {
      $x = 334
      $y += 62
    }
    Draw-Chip $g $chip $x $y $w
    $x += $w + 18
  }
  if ($Mode -eq "plot") {
    Draw-Chart $g 614 290 340 138
  } else {
    Draw-MiniValue $g 628 288 320 138
  }
  Save-Canvas $c $Path
}

function New-AnalogScreenshot {
  param([string]$Path, [int]$Variant)
  $c = New-Canvas 1080 1920 "#132C42" "#0D1724"
  $g = $c.Graphics
  Draw-Header $g "Analog" "Aquisicao local de sinais analogicos"
  if ($Variant -eq 1) {
    Draw-ValueCard $g 60 300 960 280 "Leitura calibrada" "2,413" "V"
    Draw-Card $g 60 620 450 170 "ADC bruto" "1982" "#00C853"
    Draw-Card $g 570 620 450 170 "Nivel" "47,8 %" "#00C853"
    Draw-Card $g 60 840 960 170 "Conexao" "Wi-Fi HTTP conectado em http://192.168.4.1/read"
    Draw-Card $g 60 1060 960 230 "Amostra" "Arduino Uno - Pino A0`nTensao, percentual, 4-20 mA e engenharia na mesma leitura."
  } elseif ($Variant -eq 2) {
    Draw-Card $g 60 300 960 190 "Wi-Fi HTTP" "Leitura em endpoint local configurado pelo usuario."
    Draw-Card $g 60 530 960 190 "USB Serial OTG" "Conexao direta com Arduino, ESP32 ou ESP8266 por cabo OTG."
    Draw-Card $g 60 760 960 210 "Bluetooth Classic" "Conexao SPP com dispositivos ja pareados, como HC-05, HC-06 e ESP32."
    Draw-Card $g 60 1010 960 180 "Permissoes ajustadas" "Sem varredura BLE e sem permissao de localizacao."
  } elseif ($Variant -eq 3) {
    Draw-Card $g 60 300 960 170 "Calibracao" "Escolha 2 pontos ou regressao linear para ajustar a leitura."
    Draw-ValueCard $g 60 520 450 230 "Bruto" "2,391" "V"
    Draw-ValueCard $g 570 520 450 230 "Calibrado" "2,413" "V"
    Draw-Card $g 60 800 960 210 "Pontos capturados" "P1: medido 0,521 -> ref 0,500`nP2: medido 4,782 -> ref 4,800"
    Draw-Card $g 60 1050 960 170 "Perfil local" "O ajuste fica salvo no proprio aparelho."
  } else {
    Draw-Card $g 60 300 960 210 "Compartilhamento" "O usuario escolhe quando enviar um resumo pela acao de compartilhar do Android."
    Draw-Card $g 60 550 960 470 "Resumo AIO" "Dispositivo: ESP32_01`nPino: GPIO34`nADC: 1982`nTensao: 2,413 V`nPercentual: 47,8 %`nConexao: USB Serial OTG"
    Draw-Card $g 60 1060 960 170 "Barramento local" "As amostras podem alimentar o AIO Plot no mesmo Android."
  }
  Save-Canvas $c $Path
}

function New-PlotScreenshot {
  param([string]$Path, [int]$Variant)
  $c = New-Canvas 1080 1920 "#132C42" "#0D1724"
  $g = $c.Graphics
  Draw-Header $g "Plot em Tempo Real" "Graficos locais para a suite AIO"
  if ($Variant -eq 1) {
    Draw-ValueCard $g 60 300 960 250 "Tensao" "2,413" "V"
    Draw-Chart $g 60 600 960 520
    Draw-Card $g 60 1160 450 170 "Janela" "60 s" "#00C853"
    Draw-Card $g 570 1160 450 170 "Pontos" "128 pts" "#00C853"
  } elseif ($Variant -eq 2) {
    Draw-Card $g 60 300 960 170 "Dispositivo" "ESP32_01"
    Draw-Card $g 60 510 960 170 "Sinal" "Tensao, ADC, Percentual, 4-20 mA ou Engenharia."
    Draw-Card $g 60 720 960 170 "Janela de tempo" "30 s, 60 s, 5 min ou 15 min."
    Draw-Chart $g 60 950 960 360
  } elseif ($Variant -eq 3) {
    Draw-ValueCard $g 60 300 960 250 "Atual" "2,413" "V"
    Draw-Card $g 60 600 450 170 "Minimo" "2,102 V" "#00C853"
    Draw-Card $g 570 600 450 170 "Maximo" "2,804 V" "#00C853"
    Draw-Card $g 60 810 450 170 "Media" "2,451 V" "#00C853"
    Draw-Card $g 570 810 450 170 "Status" "Aquisicao ativa" "#00C853"
    Draw-Chart $g 60 1040 960 320
  } else {
    Draw-Text $g "Grafico ao vivo" 34 "#20C7CC" 60 300 600 52 ([System.Drawing.FontStyle]::Bold)
    Draw-Chart $g 60 370 960 960
    Draw-Card $g 60 1370 960 160 "Tela cheia" "Toque longo no grafico para alternar a visualizacao."
  }
  Save-Canvas $c $Path
}

$root = (Resolve-Path (Join-Path $PSScriptRoot "..\..")).Path
$analogLogoPath = Join-Path $root "android\app-analog\src\main\res\drawable-nodpi\company_logo.png"
$plotLogoPath = Join-Path $root "android\app-plot\src\main\res\drawable-nodpi\company_logo.png"
$analogAssets = Join-Path $PSScriptRoot "aio-analog\assets"
$plotAssets = Join-Path $PSScriptRoot "aio-plot\assets"

if (!(Test-Path $analogLogoPath)) {
  throw "Logo do AIO Analog nao encontrado: $analogLogoPath"
}
if (!(Test-Path $plotLogoPath)) {
  throw "Logo do AIO Plot nao encontrado: $plotLogoPath"
}

Save-AppIcon512 $analogLogoPath (Join-Path $analogAssets "app-icon-512.png")
Save-AppIcon512 $plotLogoPath (Join-Path $plotAssets "app-icon-512.png")

$analogLogo = [System.Drawing.Image]::FromFile($analogLogoPath)
try {
  New-FeatureGraphic (Join-Path $analogAssets "feature-graphic-aio-analog-1024x500.png") "AIO Analog" "Aquisicao analogica local" @("Wi-Fi HTTP", "USB OTG", "Bluetooth Classic", "Calibracao") "analog" $analogLogo
} finally {
  $analogLogo.Dispose()
}

$plotLogo = [System.Drawing.Image]::FromFile($plotLogoPath)
try {
  New-FeatureGraphic (Join-Path $plotAssets "feature-graphic-aio-plot-1024x500.png") "AIO Plot" "Graficos em tempo real" @("Grafico ao vivo", "Estatisticas", "Tela cheia", "Suite AIO") "plot" $plotLogo
} finally {
  $plotLogo.Dispose()
}

New-AnalogScreenshot (Join-Path $analogAssets "phone-screenshot-01-dashboard-1080x1920.png") 1
New-AnalogScreenshot (Join-Path $analogAssets "phone-screenshot-02-transports-1080x1920.png") 2
New-AnalogScreenshot (Join-Path $analogAssets "phone-screenshot-03-calibration-1080x1920.png") 3
New-AnalogScreenshot (Join-Path $analogAssets "phone-screenshot-04-share-1080x1920.png") 4

New-PlotScreenshot (Join-Path $plotAssets "phone-screenshot-01-live-chart-1080x1920.png") 1
New-PlotScreenshot (Join-Path $plotAssets "phone-screenshot-02-signal-selection-1080x1920.png") 2
New-PlotScreenshot (Join-Path $plotAssets "phone-screenshot-03-stats-1080x1920.png") 3
New-PlotScreenshot (Join-Path $plotAssets "phone-screenshot-04-fullscreen-1080x1920.png") 4

Write-Host "Play Store assets generated."
