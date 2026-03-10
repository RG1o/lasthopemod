Add-Type -AssemblyName System.Drawing

$bmp = New-Object System.Drawing.Bitmap(16,16)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.Clear([System.Drawing.Color]::FromArgb(0,0,0,0))

$brush = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(96,160,48))
$g.FillRectangle($brush, 6, 0, 4, 16)
$g.FillRectangle($brush, 0, 6, 16, 4)

$bmp.Save("C:\Users\nmate\Downloads\compass-template-1.21.10 (1)\src\main\resources\assets\lasthope\textures\block\tomato_stage0.png", [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose()
$bmp.Dispose()
Write-Host "Texture created!"
