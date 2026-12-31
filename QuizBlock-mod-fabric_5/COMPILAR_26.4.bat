@echo off
rem Compila QuizBlock para Minecraft 26.4 con doble clic.
setlocal
cd /d "%~dp0"
set "MC=26.4"
set "JDK=%LOCALAPPDATA%\QuizBlock\jdk25"

if not exist gradle\wrapper\gradle-wrapper.jar (
    echo Descomprime el zip completo ^(clic derecho ^> Extraer todo^) y ejecuta este archivo desde esa carpeta.
    pause
    exit /b 1
)

call :buscar
if defined JAVA25 goto compilar
echo Descargando Java 25 de adoptium.net. Solo la primera vez, unos 200 MB...
if not exist "%JDK%" mkdir "%JDK%"
curl -L --fail -o "%JDK%\jdk.zip" "https://api.adoptium.net/v3/binary/latest/25/ga/windows/x64/jdk/hotspot/normal/eclipse"
if errorlevel 1 goto sinjava
tar -xf "%JDK%\jdk.zip" -C "%JDK%"
if errorlevel 1 goto sinjava
del "%JDK%\jdk.zip"
call :buscar
if not defined JAVA25 goto sinjava

:compilar
set "JAVA_HOME=%JAVA25%"
echo Compilando para Minecraft %MC%. La primera vez tarda varios minutos, no cierres la ventana...
call gradlew.bat build "-Pmc=%MC%" --no-daemon > registro.txt 2>&1
if errorlevel 1 goto fallo
echo.
echo LISTO. El .jar esta en la carpeta "salida".
explorer salida
pause
exit /b 0

:fallo
echo.
echo FALLO. El error quedo guardado en registro.txt.
pause
exit /b 1

:sinjava
echo.
echo No se pudo preparar Java 25. Revisa tu conexion y vuelve a intentarlo.
pause
exit /b 1

:buscar
set "JAVA25="
for /d %%d in ("%JDK%\jdk-25*") do if exist "%%d\bin\javac.exe" set "JAVA25=%%d"
exit /b 0
