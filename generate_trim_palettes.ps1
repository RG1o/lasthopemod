Add-Type -AssemblyName System.Drawing

# Палітра база для тріму (базові 16 кольорів з trim_palette)
$basePalette = @(
    [System.Drawing.Color]::FromArgb(255, 229, 229, 207),  # 0 - Iron-like
    [System.Drawing.Color]::FromArgb(255, 255, 255, 255),  # 1 - Lighter
    [System.Drawing.Color]::FromArgb(255, 200, 200, 180),  # 2
    [System.Drawing.Color]::FromArgb(255, 180, 180, 160),  # 3
    [System.Drawing.Color]::FromArgb(255, 160, 160, 140),  # 4
    [System.Drawing.Color]::FromArgb(255, 140, 140, 120),  # 5
    [System.Drawing.Color]::FromArgb(255, 120, 120, 100),  # 6
    [System.Drawing.Color]::FromArgb(255, 100, 100, 80),   # 7
    [System.Drawing.Color]::FromArgb(255, 80, 80, 60),     # 8
    [System.Drawing.Color]::FromArgb(255, 60, 60, 40),     # 9
    [System.Drawing.Color]::FromArgb(255, 40, 40, 20),     # 10
    [System.Drawing.Color]::FromArgb(255, 20, 20, 0),      # 11 - Darker
    [System.Drawing.Color]::FromArgb(255, 230, 230, 210),  # 12
    [System.Drawing.Color]::FromArgb(255, 210, 210, 190),  # 13
    [System.Drawing.Color]::FromArgb(255, 190, 190, 170),  # 14
    [System.Drawing.Color]::FromArgb(255, 170, 170, 150)   # 15
)

# Призмарин палітра - основний 16 кольорів для тріму в порядку від світлого до темного
$prismarinePalette = @(
    [System.Drawing.Color]::FromArgb(255, 160, 220, 200),  # 0 - Light prismarine
    [System.Drawing.Color]::FromArgb(255, 150, 210, 190),  # 1
    [System.Drawing.Color]::FromArgb(255, 140, 200, 180),  # 2
    [System.Drawing.Color]::FromArgb(255, 130, 190, 170),  # 3
    [System.Drawing.Color]::FromArgb(255, 120, 180, 160),  # 4
    [System.Drawing.Color]::FromArgb(255, 110, 170, 150),  # 5
    [System.Drawing.Color]::FromArgb(255, 100, 160, 140),  # 6
    [System.Drawing.Color]::FromArgb(255, 90, 150, 130),   # 7
    [System.Drawing.Color]::FromArgb(255, 80, 140, 120),   # 8
    [System.Drawing.Color]::FromArgb(255, 70, 130, 110),   # 9
    [System.Drawing.Color]::FromArgb(255, 60, 120, 100),   # 10
    [System.Drawing.Color]::FromArgb(255, 50, 110, 90),    # 11
    [System.Drawing.Color]::FromArgb(255, 40, 100, 80),    # 12
    [System.Drawing.Color]::FromArgb(255, 30, 80, 60),     # 13
    [System.Drawing.Color]::FromArgb(255, 20, 70, 50),     # 14
    [System.Drawing.Color]::FromArgb(255, 10, 60, 40)      # 15 - Dark prismarine
)

# Генеруємо trim_palette.png (1x16)
Write-Host "Generating trim_palette.png..."
$paletteBmp = New-Object System.Drawing.Bitmap(1, 16)
for ($i = 0; $i -lt 16; $i++) {
    $paletteBmp.SetPixel(0, $i, $basePalette[$i])
}
$paletteBmp.Save("D:\Telegram\discord2fa-mod\lasthopemod\src\main\resources\assets\lasthope\textures\trims\color_palettes\trim_palette.png", [System.Drawing.Imaging.ImageFormat]::Png)
$paletteBmp.Dispose()

# Генеруємо prismarine.png (1x16) - паліта для призмарину
Write-Host "Generating prismarine.png..."
$prismarineBmp = New-Object System.Drawing.Bitmap(1, 16)
for ($i = 0; $i -lt 16; $i++) {
    $prismarineBmp.SetPixel(0, $i, $prismarinePalette[$i])
}
$prismarineBmp.Save("D:\Telegram\discord2fa-mod\lasthopemod\src\main\resources\assets\lasthope\textures\trims\color_palettes\prismarine.png", [System.Drawing.Imaging.ImageFormat]::Png)
$prismarineBmp.Dispose()

Write-Host "Trim palettes generated successfully!"

