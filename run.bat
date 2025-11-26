@echo off
TITLE Docker Deployment Script

echo --- Deteniendo contenedores antiguos ---
:: El "2>nul" oculta el error si el contenedor no existe (primera ejecucion)
docker container stop tomcat 2>nul
docker container stop mosquitto 2>nul

echo.
echo --- Eliminando contenedores antiguos ---
docker container rm tomcat 2>nul
docker container rm mosquitto 2>nul

echo.
echo --- Eliminando imagenes antiguas ---
docker image rm tomcat_image 2>nul
docker image rm mosquitto_image 2>nul

echo.
echo --- Construyendo nuevas imagenes ---
:: Asegurate de ejecutar este script desde la carpeta que contiene ./tomcat y ./mosquitto
docker build -t tomcat_image ./tomcat
if %errorlevel% neq 0 (
    echo Error al construir tomcat_image
    pause
    exit /b %errorlevel%
)

docker build -t mosquitto_image ./mosquitto
if %errorlevel% neq 0 (
    echo Error al construir mosquitto_image
    pause
    exit /b %errorlevel%
)

echo.
echo --- Creando contenedores ---
docker container create -p 8080:8080 --name tomcat tomcat_image
docker container create -p 1883:1883 --name mosquitto mosquitto_image

echo.
echo --- Arrancando servicios ---
docker container start tomcat
docker container start mosquitto

echo.
echo --- Despliegue completado ---
pause