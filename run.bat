@echo off
cd /d "%~dp0"
if not exist out (
  call compile.bat
)
java -Xmx4g -cp out tr.edu.bmi.library.Main %*
