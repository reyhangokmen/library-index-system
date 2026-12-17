@echo off
cd /d "%~dp0"
call compile.bat
java -Xmx6g -cp out tr.edu.bmi.library.Main bench
