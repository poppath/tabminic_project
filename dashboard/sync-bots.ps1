# Pull bots.json from the Mac mini (Tailscale) and push it to the TabMiniC dashboard app.
# If the download fails or is not valid JSON, the existing file on the device is left untouched.
$ErrorActionPreference = 'Stop'
$Url    = 'http://100.122.219.24:8787/bots.json'
$Remote = '/sdcard/Android/data/com.poppath.tabmini.dashboard/files/bots.json'
$Serial = 'F5E95305'

$adb = (Get-Command adb -ErrorAction SilentlyContinue).Source
if (-not $adb) {
    $adb = Get-ChildItem "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Filter adb.exe -Recurse -ErrorAction SilentlyContinue |
        Select-Object -First 1 -ExpandProperty FullName
}
if (-not $adb) { Write-Error 'adb not found'; exit 2 }

$tmp = Join-Path $env:TEMP 'tabminic-bots.json'
try {
    $r = Invoke-WebRequest $Url -UseBasicParsing -TimeoutSec 15
    $null = $r.Content | ConvertFrom-Json          # validate
    [IO.File]::WriteAllText($tmp, $r.Content, (New-Object Text.UTF8Encoding($false)))
} catch {
    Write-Warning "Fetch failed, keeping previous file: $($_.Exception.Message)"
    exit 1
}

& $adb -s $Serial shell mkdir -p /sdcard/Android/data/com.poppath.tabmini.dashboard/files 2>&1 | Out-Null
& $adb -s $Serial push $tmp $Remote
if ($LASTEXITCODE -ne 0) { Write-Warning 'adb push failed (device not connected?)'; exit 3 }
Write-Output "Synced bots.json at $(Get-Date -Format s)"
