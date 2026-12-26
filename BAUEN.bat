@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo FEHLER - kopiere die Meldung oben und schick sie Claude.
) else (
  echo.
  echo FERTIG - die Jar liegt im Ordner build\libs
)
pause
