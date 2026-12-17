@echo off
cd /d "%~dp0"
call compile.bat
java -Xmx6g -cp out tr.edu.bmi.library.Main build 1000000
