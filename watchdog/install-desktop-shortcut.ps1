$ErrorActionPreference = "Stop"

$appDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$launcher = Join-Path $appDir "Enterprise Watchdog.cmd"

if (-not (Test-Path $launcher)) {
    throw "Launcher was not found: $launcher"
}

$desktopCandidates = @(
    [Environment]::GetFolderPath("Desktop"),
    [Environment]::GetFolderPath("DesktopDirectory"),
    (Join-Path $env:USERPROFILE "Desktop"),
    (Join-Path $env:USERPROFILE "OneDrive\Desktop")
) | Where-Object { $_ -and (Test-Path $_) }

if (-not $desktopCandidates -or $desktopCandidates.Count -eq 0) {
    throw "Desktop folder was not found."
}

$desktop = $desktopCandidates[0]
$shortcutPath = Join-Path $desktop "Enterprise Watchdog.lnk"

$shell = New-Object -ComObject WScript.Shell
$shortcut = $shell.CreateShortcut($shortcutPath)
$shortcut.TargetPath = $env:ComSpec
$shortcut.Arguments = "/c `"$launcher`""
$shortcut.WorkingDirectory = $appDir
$shortcut.Description = "Enterprise Watchdog"
try {
    $shortcut.Save()
    Write-Host "Desktop shortcut created:"
    Write-Host $shortcutPath
    exit 0
} catch {
    $commandPath = Join-Path $desktop "Enterprise Watchdog.cmd"
    $content = @(
        "@echo off",
        "call `"$launcher`""
    )
    Set-Content -Path $commandPath -Value $content -Encoding UTF8
    Write-Host "Desktop launcher created:"
    Write-Host $commandPath
    exit 0
}
