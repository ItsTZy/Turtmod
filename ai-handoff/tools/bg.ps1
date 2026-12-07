param([string]$cmd, [string]$a1 = "", [string]$a2 = "", [string]$a3 = "")
# Background input for the Minecraft dev window (no focus stealing): PostMessage keys/clicks/chars/wheel + PrintWindow shots.
# Coordinates are window-relative INCLUDING the title bar. Key names = System.Windows.Forms.Keys (D4, OemPeriod, F5, RShiftKey...).
Add-Type -AssemblyName System.Windows.Forms, System.Drawing
Add-Type @"
using System; using System.Runtime.InteropServices; using System.Text;
public class W {
  [DllImport("user32.dll")] public static extern bool PostMessage(IntPtr h, uint m, IntPtr w, IntPtr l);
  [DllImport("user32.dll")] public static extern uint MapVirtualKey(uint c, uint t);
  [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr h, out RECT r);
  [DllImport("user32.dll")] public static extern bool GetClientRect(IntPtr h, out RECT r);
  [DllImport("user32.dll")] public static extern bool ClientToScreen(IntPtr h, ref POINT p);
  [DllImport("user32.dll")] public static extern bool PrintWindow(IntPtr h, IntPtr dc, uint f);
  [DllImport("user32.dll")] public static extern bool EnumWindows(EnumProc p, IntPtr l);
  [DllImport("user32.dll")] public static extern int GetWindowText(IntPtr h, StringBuilder s, int n);
  [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr h);
  public delegate bool EnumProc(IntPtr h, IntPtr l);
  public struct RECT { public int L, T, R, B; }
  public struct POINT { public int X, Y; }
  public static IntPtr Find(string part) {
    IntPtr found = IntPtr.Zero;
    EnumWindows((h, l) => { if (!IsWindowVisible(h)) return true; var sb = new StringBuilder(256); GetWindowText(h, sb, 256);
      if (sb.ToString().StartsWith(part)) { found = h; return false; } return true; }, IntPtr.Zero);
    return found;
  }
}
"@
if ($env:MCPID) { $h = (Get-Process -Id ([int]$env:MCPID)).MainWindowHandle } else { Write-Output "set MCPID (dev client pid) first"; exit 1 }
if ($h -eq [IntPtr]::Zero) { Write-Output "no window"; exit 1 }
function MkLP($vk, $up) {
  $sc = [W]::MapVirtualKey($vk, 0)
  $ext = @(0xA1, 0xA3, 0xA5, 0x2E, 0x2D, 0x24, 0x23, 0x21, 0x22, 0x25, 0x26, 0x27, 0x28) -contains $vk
  $lp = 1 -bor ($sc -shl 16)
  if ($ext) { $lp = $lp -bor (1 -shl 24) }
  if ($up) { $lp = $lp -bor (3 -shl 30) }
  return [IntPtr][int64]([uint32]$lp)
}
function ClientOffset() {
  $r = New-Object W+RECT; [W]::GetWindowRect($h, [ref]$r) | Out-Null
  $p = New-Object W+POINT; [W]::ClientToScreen($h, [ref]$p) | Out-Null
  return @(($p.X - $r.L), ($p.Y - $r.T))
}
function MkPos($x, $y) { $o = ClientOffset; $cx = [int]$x - $o[0]; $cy = [int]$y - $o[1]; return [IntPtr](($cy -shl 16) -bor ($cx -band 0xFFFF)) }
switch ($cmd) {
  "key" {   # key <Name> [holdMs]
    $vk = [int][System.Windows.Forms.Keys]$a1
    [W]::PostMessage($h, 0x100, [IntPtr]$vk, (MkLP $vk $false)) | Out-Null
    Start-Sleep -Milliseconds ([int]($(if ($a2) { $a2 } else { 60 })))
    [W]::PostMessage($h, 0x101, [IntPtr]$vk, (MkLP $vk $true)) | Out-Null }
  "down" { $vk = [int][System.Windows.Forms.Keys]$a1; [W]::PostMessage($h, 0x100, [IntPtr]$vk, (MkLP $vk $false)) | Out-Null }
  "up" { $vk = [int][System.Windows.Forms.Keys]$a1; [W]::PostMessage($h, 0x101, [IntPtr]$vk, (MkLP $vk $true)) | Out-Null }
  "chars" { foreach ($c in $a1.ToCharArray()) { [W]::PostMessage($h, 0x102, [IntPtr][int]$c, [IntPtr]1) | Out-Null; Start-Sleep -Milliseconds 15 } }
  "click" {   # click x y [right]
    $l = MkPos $a1 $a2
    [W]::PostMessage($h, 0x200, [IntPtr]0, $l) | Out-Null; Start-Sleep -Milliseconds 40
    if ($a3 -eq "right") { [W]::PostMessage($h, 0x204, [IntPtr]2, $l) | Out-Null; Start-Sleep -Milliseconds 50; [W]::PostMessage($h, 0x205, [IntPtr]0, $l) | Out-Null }
    else { [W]::PostMessage($h, 0x201, [IntPtr]1, $l) | Out-Null; Start-Sleep -Milliseconds 50; [W]::PostMessage($h, 0x202, [IntPtr]0, $l) | Out-Null } }
  "rhold" {   # rhold x y ms : hold right mouse for ms
    $l = MkPos $a1 $a2
    [W]::PostMessage($h, 0x204, [IntPtr]2, $l) | Out-Null; Start-Sleep -Milliseconds ([int]$a3); [W]::PostMessage($h, 0x205, [IntPtr]0, $l) | Out-Null }
  "rdown" { [W]::PostMessage($h, 0x204, [IntPtr]2, (MkPos $a1 $a2)) | Out-Null }
  "rup" { [W]::PostMessage($h, 0x205, [IntPtr]0, (MkPos $a1 $a2)) | Out-Null }
  "move" { [W]::PostMessage($h, 0x200, [IntPtr]0, (MkPos $a1 $a2)) | Out-Null }
  "wheel" { $n = [int]($a3.Substring(1)); if ($a3.StartsWith("d")) { $n = -$n }; $d = $n * 120; $r = New-Object W+RECT; [W]::GetWindowRect($h, [ref]$r) | Out-Null
    $sl = [IntPtr]((([int]$a2 + $r.T) -shl 16) -bor (([int]$a1 + $r.L) -band 0xFFFF))
    $ok = [W]::PostMessage($h, 0x20A, [IntPtr]([int]($d -shl 16)), $sl); Write-Output "wheel d=$d ok=$ok" }
  "shot" {
    $r = New-Object W+RECT; [W]::GetWindowRect($h, [ref]$r) | Out-Null
    $bmp = New-Object System.Drawing.Bitmap ($r.R - $r.L), ($r.B - $r.T)
    $g = [System.Drawing.Graphics]::FromImage($bmp); $dc = $g.GetHdc()
    [W]::PrintWindow($h, $dc, 2) | Out-Null; $g.ReleaseHdc($dc); $g.Dispose()
    $bmp.Save($a1, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose(); Write-Output "saved $a1" }
  "size" { $r = New-Object W+RECT; [W]::GetWindowRect($h, [ref]$r) | Out-Null; Write-Output "$($r.R - $r.L)x$($r.B - $r.T) offset $(ClientOffset)" }
}
if ($cmd -eq "close") { [W]::PostMessage($h, 0x10, [IntPtr]0, [IntPtr]0) | Out-Null; Write-Output "close sent" }
if ($cmd -eq "drag") {   # drag x1 y1 x2 y2
  $p = $a3.Split(","); $x2 = [int]$p[0]; $y2 = [int]$p[1]
  [W]::PostMessage($h, 0x200, [IntPtr]0, (MkPos $a1 $a2)) | Out-Null; Start-Sleep -Milliseconds 60
  [W]::PostMessage($h, 0x201, [IntPtr]1, (MkPos $a1 $a2)) | Out-Null; Start-Sleep -Milliseconds 60
  for ($i = 1; $i -le 12; $i++) { $x = [int]$a1 + ($x2 - [int]$a1) * $i / 12; $y = [int]$a2 + ($y2 - [int]$a2) * $i / 12
    [W]::PostMessage($h, 0x200, [IntPtr]1, (MkPos $x $y)) | Out-Null; Start-Sleep -Milliseconds 30 }
  [W]::PostMessage($h, 0x202, [IntPtr]0, (MkPos $x2 $y2)) | Out-Null; Write-Output "dragged" }
if ($cmd -eq "clickshot") {   # clickshot x y out.png [delayMs]
  $l = MkPos $a1 $a2
  [W]::PostMessage($h, 0x201, [IntPtr]1, $l) | Out-Null; Start-Sleep -Milliseconds 40; [W]::PostMessage($h, 0x202, [IntPtr]0, $l) | Out-Null
  Start-Sleep -Milliseconds 120
  $r = New-Object W+RECT; [W]::GetWindowRect($h, [ref]$r) | Out-Null
  $bmp = New-Object System.Drawing.Bitmap ($r.R - $r.L), ($r.B - $r.T)
  $g = [System.Drawing.Graphics]::FromImage($bmp); $dc = $g.GetHdc()
  [W]::PrintWindow($h, $dc, 2) | Out-Null; $g.ReleaseHdc($dc); $g.Dispose()
  $bmp.Save($a3, [System.Drawing.Imaging.ImageFormat]::Png); $bmp.Dispose(); Write-Output "clickshot $a3" }
if ($cmd -eq "focus") {   # make GLFW think the window is focused (no real focus steal): WM_ACTIVATE + WM_SETFOCUS
  [W]::PostMessage($h, 0x0006, [IntPtr]1, [IntPtr]0) | Out-Null; [W]::PostMessage($h, 0x0007, [IntPtr]0, [IntPtr]0) | Out-Null; Write-Output "focus sent" }
if ($cmd -eq "altdown") { $lp = [IntPtr][int64]([uint32](1 -bor (0x38 -shl 16) -bor (1 -shl 29))); [W]::PostMessage($h, 0x104, [IntPtr]0x12, $lp) | Out-Null; Write-Output "alt down" }
if ($cmd -eq "altup") { $lp = [IntPtr]([int64]1 -bor ([int64]0x38 -shl 16) -bor ([int64]3 -shl 30)); [W]::PostMessage($h, 0x105, [IntPtr]0x12, $lp) | Out-Null; Write-Output "alt up" }
if ($cmd -eq "dragslow") {   # dragslow x1 y1 x2,y2 : press, 30 small moves, release (for drag tests)
  $p = $a3.Split(","); $x2 = [int]$p[0]; $y2 = [int]$p[1]
  [W]::PostMessage($h, 0x200, [IntPtr]0, (MkPos $a1 $a2)) | Out-Null; Start-Sleep -Milliseconds 80
  [W]::PostMessage($h, 0x201, [IntPtr]1, (MkPos $a1 $a2)) | Out-Null; Start-Sleep -Milliseconds 80
  for ($i = 1; $i -le 30; $i++) { $x = [int]$a1 + ($x2 - [int]$a1) * $i / 30; $y = [int]$a2 + ($y2 - [int]$a2) * $i / 30
    [W]::PostMessage($h, 0x200, [IntPtr]1, (MkPos $x $y)) | Out-Null; Start-Sleep -Milliseconds 35 }
  Start-Sleep -Milliseconds 150
  if ($a2 -ne "hold") { [W]::PostMessage($h, 0x202, [IntPtr]0, (MkPos $x2 $y2)) | Out-Null }
  Write-Output "dragged slow" }
if ($cmd -eq "lup") { [W]::PostMessage($h, 0x202, [IntPtr]0, (MkPos $a1 $a2)) | Out-Null; Write-Output "released" }
if ($cmd -eq "dragnr") {   # dragnr x1 y1 x2,y2 : press + move, no release (pair with lup)
  $p = $a3.Split(","); $x2 = [int]$p[0]; $y2 = [int]$p[1]
  [W]::PostMessage($h, 0x200, [IntPtr]0, (MkPos $a1 $a2)) | Out-Null; Start-Sleep -Milliseconds 80
  [W]::PostMessage($h, 0x201, [IntPtr]1, (MkPos $a1 $a2)) | Out-Null; Start-Sleep -Milliseconds 80
  for ($i = 1; $i -le 30; $i++) { $x = [int]$a1 + ($x2 - [int]$a1) * $i / 30; $y = [int]$a2 + ($y2 - [int]$a2) * $i / 30
    [W]::PostMessage($h, 0x200, [IntPtr]1, (MkPos $x $y)) | Out-Null; Start-Sleep -Milliseconds 35 }
  Write-Output "dragging (not released)" }
