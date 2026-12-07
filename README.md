# PL2 — Monitorización ubicua

Aplicación de monitorización de una ciudad inteligente. Recibe mediciones de sensores por MQTT, las almacena en PostgreSQL y permite consultarlas desde una interfaz web o mediante una API JSON. También publica órdenes MQTT para los actuadores asociados a semáforos.

## Arquitectura

El despliegue local se compone de tres servicios coordinados con Docker Compose:

- **Mosquitto**: broker MQTT. Escucha MQTT en `1883` y MQTT sobre WebSocket en `9001`.
- **PostgreSQL**: base de datos `ubicua`. El esquema y los datos de demostración se crean desde `postgres/initdb/init.sql` al inicializar por primera vez el volumen de la base de datos.
- **Tomcat**: sirve la aplicación Java (`serverUbicua.war`) en el puerto `8080`. La aplicación se compila con Maven y Java 21 y utiliza Jakarta Servlet, el cliente MQTT Paho y el driver JDBC de PostgreSQL.

Los servicios se conectan por la red interna `ubicua-net`. Tomcat espera a que PostgreSQL y Mosquitto estén saludables antes de arrancar. PostgreSQL no publica su puerto al equipo anfitrión; se accede desde los otros contenedores.

```text
Sensores ──MQTT──> Mosquitto ──> Tomcat ──JDBC──> PostgreSQL
                                  │                    ▲
Navegador ──HTTP/JSON─────────────┘                    │
             Tomcat ───────────── consultas ──────────┘
             Tomcat ──MQTT──> Mosquitto ──> actuadores
```

## Funcionamiento

### Recepción y almacenamiento de mediciones

Al desplegar la aplicación, Tomcat se suscribe al tópico MQTT `#` (todos los tópicos). Los mensajes que terminan en `tomcat_message` se consideran órdenes para actuadores y no se guardan como mediciones. Los demás mensajes cuyo contenido sea JSON se procesan como mediciones; los mensajes que no sean JSON se ignoran.

El mensaje JSON contiene los campos comunes `sensor_id`, `sensor_type`, `street_id`, `timestamp`, `location` y `data`. La aplicación inserta los datos comunes en `ubicua.mediciones_base` y los datos específicos en una tabla hija, dentro de una transacción:

| `sensor_type` | Tabla de datos específicos |
| --- | --- |
| `weather` | `ubicua.datos_meteorologicos` |
| `traffic_counter` | `ubicua.datos_trafico` |
| `traffic_light` | `ubicua.datos_semaforos` |
| `information_display` | `ubicua.datos_pantallas` |

La clave foránea de cada tabla hija apunta a `mediciones_base`. Se descartan las lecturas repetidas para la misma combinación de calle, sensor y fecha/hora.

Los publicadores de sensores deben enviar JSON con el formato y los campos específicos del tipo correspondiente. Por ejemplo, la estructura general es:

```json
{
  "sensor_id": "WS_RET_01",
  "sensor_type": "weather",
  "street_id": "ST_005",
  "timestamp": "2025-10-01T15:00:00Z",
  "location": {
    "latitude": 40.415,
    "longitude": -3.683,
    "altitude_meters": 660,
    "district": "Retiro",
    "neighborhood": "Jerónimos"
  },
  "data": {
    "temperature_celsius": 15.5,
    "humidity_percent": 45.0,
    "air_quality_index": 30,
    "wind_speed_kmh": 10.5,
    "wind_direction_degrees": 180,
    "atmospheric_pressure_hpa": 1013.0,
    "uv_index": 4
  }
}
```

Este ejemplo corresponde a un mensaje de meteorología. Los campos requeridos de `data` cambian según `sensor_type`; se pueden consultar en `tomcat/server/src/main/java/Logic/Logic.java` y en las tablas de `postgres/initdb/init.sql`.

### Interfaz y API

La interfaz web ofrece dos modos:

- **Histórico**: lista mediciones y permite filtrar por fecha, tipo, calle y sensor.
- **Tiempo real**: muestra la medición más reciente de cada sensor y permite activar el actuador de los semáforos. El auto-refresco de la página consulta periódicamente la API; no es una conexión de streaming.

La interfaz inicializa la página sin fecha seleccionada. La base incluye datos de demostración fechados en octubre de 2025, por lo que para verlos se puede dejar la fecha vacía o elegir una fecha de esos datos.

Endpoints disponibles (todos bajo `/serverUbicua`):

| Endpoint | Uso |
| --- | --- |
| `GET /GetData` | Consulta mediciones. Parámetros opcionales: `date`, `street_id`, `sensor_id`, `sensor_type` y `mode=latest`. Sin `mode=latest`, devuelve el histórico ordenado por fecha descendente; el parámetro `date` filtra este modo histórico. |
| `GET /GetStreets` | Devuelve los identificadores de calles con mediciones. |
| `GET /GetSensors?street_id=ST_001` | Devuelve los sensores asociados a una calle. |
| `GET /ActivateActuator?sensor_id=TL_GV_01&street_id=ST_001` | Publica una orden MQTT de activación manual. |

Ejemplos:

```text
http://localhost:8080/serverUbicua/GetData?mode=latest
http://localhost:8080/serverUbicua/GetData?date=2025-10-01&street_id=ST_001
http://localhost:8080/serverUbicua/GetStreets
http://localhost:8080/serverUbicua/GetSensors?street_id=ST_001
```

La activación manual publica `server_activation` en `sensors/{street_id}/{sensor_id}/tomcat_message`. Al guardar una lectura de un semáforo, la aplicación también publica `bus_coming` y/o `pedestrian_button_pressed` en ese tópico si los campos respectivos son `true`.

## Requisitos

- Docker Engine y el complemento Docker Compose (`docker compose`).
- Maven 3.8 o posterior.
- JDK 21 para compilar la aplicación.
- Puertos `8080`, `1883` y `9001` disponibles en el equipo.

## Despliegue local

Desde la raíz del repositorio:

1. Compila el WAR. El nombre y la ruta resultantes deben ser `tomcat/server/target/serverUbicua.war`, ya que Compose monta ese archivo en Tomcat.

   ```bash
   mvn -f tomcat/server/pom.xml clean package
   ```

2. Construye las imágenes y arranca los servicios:

   ```bash
   docker compose up --build -d
   ```

3. Comprueba el estado de los contenedores:

   ```bash
   docker compose ps
   ```

   Espera a que PostgreSQL, Mosquitto y Tomcat estén en estado saludable (Tomcat puede tardar unos segundos en desplegar el WAR).

4. Abre la aplicación:

   ```text
   http://localhost:8080/serverUbicua/
   ```

Para ver los datos de demostración, usa el modo histórico sin filtro de fecha o selecciona una fecha con datos, como `2025-10-01` o `2025-10-02`.

### Enviar una medición de prueba

Con los contenedores en marcha y `mosquitto_pub` instalado en el equipo, publica un JSON válido en cualquier tópico (la aplicación está suscrita a `#`). Por ejemplo:

```bash
mosquitto_pub -h localhost -p 1883 \
  -t sensors/ST_005/WS_RET_01/data \
  -m '{"sensor_id":"WS_RET_01","sensor_type":"weather","street_id":"ST_005","timestamp":"2025-10-03T12:00:00Z","location":{"latitude":40.415,"longitude":-3.683,"altitude_meters":660,"district":"Retiro","neighborhood":"Jerónimos"},"data":{"temperature_celsius":18.0,"humidity_percent":50.0,"air_quality_index":25,"wind_speed_kmh":8.0,"wind_direction_degrees":180,"atmospheric_pressure_hpa":1015.0,"uv_index":3}}'
```

Después consulta `http://localhost:8080/serverUbicua/GetData?date=2025-10-03` o actualiza la interfaz. El identificador y la marca temporal deben ser nuevos, ya que las lecturas duplicadas se descartan.

### Logs y parada

```bash
# Seguir los logs de todos los servicios
docker compose logs -f

# Consultar solo los logs de Tomcat
docker compose logs -f tomcat

# Parar los contenedores conservando los datos
docker compose down
```

La base de datos persiste en el volumen Docker `postgres-data`. Mosquitto conserva los datos y logs en `mosquitto/data` y `mosquitto/log` del repositorio.

> **Reinicializar PostgreSQL:** los scripts de `postgres/initdb` solo se ejecutan cuando el directorio de datos está vacío. Para borrar la base persistida y volver a cargar el esquema y los datos de demostración, usa `docker compose down -v` y vuelve a arrancar con `docker compose up --build -d`. Esto elimina definitivamente los datos almacenados en el volumen.

## Configuración y seguridad

La configuración actual es adecuada para prácticas y pruebas locales, no para exponer el sistema a Internet:

- Mosquitto permite conexiones anónimas en MQTT y WebSocket (`allow_anonymous true`).
- Las credenciales de PostgreSQL están definidas como `postgres` / `postgres` en `docker-compose.yml` y en `tomcat/dependencies/context.xml`.
- La configuración de MQTT y la conexión JDBC están fijadas en el código/configuración del proyecto.
- La publicación de órdenes de actuadores no incorpora autenticación de usuario.

Antes de un despliegue real, se deben restringir los puertos, configurar autenticación y permisos en MQTT, cambiar y externalizar credenciales, y proteger la API y las órdenes a actuadores.

## Estructura relevante

```text
.
├── docker-compose.yml
├── mosquitto/
│   ├── Dockerfile
│   └── config/mosquitto.conf
├── postgres/
│   ├── Dockerfile
│   └── initdb/init.sql
└── tomcat/
    ├── Dockerfile
    ├── dependencies/
    │   ├── context.xml
    │   └── postgresql-42.7.3.jar
    └── server/
        ├── pom.xml
        └── src/main/
            ├── java/       # lógica, servlets, MQTT y acceso a datos
            └── webapp/     # interfaz HTML, CSS y JavaScript
```
