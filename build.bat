@echo off
rem Rebuilds LANtern.jar after you change the code. Needs JDK 17 or newer.
cd /d "%~dp0"
if exist out rmdir /s /q out
mkdir out
javac -d out src\lantern\*.java || goto fail
copy resources\logo.png out\ >nul
jar --create --file LANtern.jar --manifest installer\manifest.txt -C out . || goto fail
echo Done. Run it with:  java -jar LANtern.jar
pause
exit /b 0
:fail
echo BUILD FAILED - read the error above.
pause
exit /b 1
