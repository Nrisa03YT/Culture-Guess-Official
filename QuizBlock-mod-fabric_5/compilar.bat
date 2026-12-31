@echo off
rem Sin argumentos compila todas las versiones. Ejemplo de una sola: compilar.bat 26.4.1
cd /d "%~dp0"
for %%f in (build.gradle settings.gradle gradlew.bat gradle\wrapper\gradle-wrapper.jar) do (
    if not exist "%%f" (
        echo Falta %%f. Descomprime el zip completo ^(clic derecho ^> Extraer todo^) y ejecuta compilar.bat desde esa carpeta.
        pause
        exit /b 1
    )
)
set VERSIONES=1.21 1.21.1 1.21.2 1.21.3 1.21.4 1.21.5 1.21.6 1.21.7 1.21.8 1.21.9 1.21.10 1.21.11 26.1 26.1.1 26.1.2 26.2 26.3 26.4 26.4.1
if not "%~1"=="" set VERSIONES=%~1
del fallos.txt 2>nul
for %%v in (%VERSIONES%) do (
    echo ===== Compilando %%v =====
    call gradlew.bat build "-Pmc=%%v"
    if errorlevel 1 echo %%v>>fallos.txt
)
if exist fallos.txt (
    echo.
    echo Fallaron estas versiones:
    type fallos.txt
) else (
    echo.
    echo Listo. Los .jar estan en la carpeta "salida".
)
pause
