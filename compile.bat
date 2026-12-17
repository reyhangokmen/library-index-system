@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
for /r src\main\java %%f in (*.java) do set FILES=!FILES! "%%f"
javac -encoding UTF-8 -d out src\main\java\tr\edu\bmi\library\model\BookRecord.java src\main\java\tr\edu\bmi\library\parse\RecordParser.java src\main\java\tr\edu\bmi\library\storage\DataFile.java src\main\java\tr\edu\bmi\library\index\HashFn.java src\main\java\tr\edu\bmi\library\index\HashIndex.java src\main\java\tr\edu\bmi\library\index\PrimaryIndex.java src\main\java\tr\edu\bmi\library\index\GenreSecondaryIndex.java src\main\java\tr\edu\bmi\library\load\DatasetLoader.java src\main\java\tr\edu\bmi\library\db\LibraryDatabase.java src\main\java\tr\edu\bmi\library\bench\BenchmarkRunner.java src\main\java\tr\edu\bmi\library\Main.java
if %ERRORLEVEL% NEQ 0 (
  echo Compile failed.
  exit /b 1
)
echo Compile OK. Run: run.bat
endlocal
