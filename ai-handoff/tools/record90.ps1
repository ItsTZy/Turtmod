# Records 90 s of your real game for the FPS check. Start Minecraft, join a world/server, then run this.
# Output: D:\turt-jfr\real-<time>.jfr  (Claude reads it afterwards)
$jcmd = "C:\Program Files\Java\jdk-25.0.3\bin\jcmd.exe"
if (-not (Test-Path $jcmd)) { $jcmd = "C:\Program Files\Java\jdk-21\bin\jcmd.exe" }
$mc = Get-Process javaw, java -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -like 'Minecraft*' } | Select-Object -First 1
if (-not $mc) { Write-Host "Minecraft isn't running. Start it, join a world, then run this again."; exit 1 }
New-Item -ItemType Directory -Force "D:\turt-jfr" | Out-Null
$out = "D:\turt-jfr\real-" + (Get-Date -Format "HHmm") + ".jfr"
& $jcmd $mc.Id JFR.start name=turt duration=90s settings=profile filename=$out | Out-Null
Write-Host "Recording 90 seconds... play normally (move, fight, open your inventory)."
for ($i = 90; $i -gt 0; $i -= 10) { Write-Host "  $i s left"; Start-Sleep -Seconds 10 }
Start-Sleep -Seconds 5
if (Test-Path $out) { Write-Host "Done: $out  - tell Claude it's ready." } else { Write-Host "Recording file not found yet, wait a few seconds and check D:\turt-jfr" }
