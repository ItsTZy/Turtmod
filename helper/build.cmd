@echo off
rem Builds TurtMod's media helper with the C# compiler included in Windows (.NET Framework 4.x). No SDK needed.
rem It reads the Windows media sessions (title, artist, cover, play state) and sends play/pause/next/previous.
rem It never records audio, never uses the network, and exits when Minecraft closes.
setlocal
set FW=%WINDIR%\Microsoft.NET\Framework64\v4.0.30319
set WM=%WINDIR%\System32\WinMetadata
set OUT=%~dp0..\src\main\resources\assets\turtmod\native
if not exist "%OUT%" mkdir "%OUT%"
"%FW%\csc.exe" -nologo -optimize+ -platform:anycpu -target:exe -out:"%OUT%\turtmod-media.exe" ^
  -r:"%WM%\Windows.Foundation.winmd" -r:"%WM%\Windows.Media.winmd" -r:"%WM%\Windows.Storage.winmd" ^
  -r:"%FW%\System.Runtime.dll" -r:"%FW%\System.Drawing.dll" "%~dp0MediaHelper.cs"
if errorlevel 1 exit /b 1
echo Built %OUT%\turtmod-media.exe
