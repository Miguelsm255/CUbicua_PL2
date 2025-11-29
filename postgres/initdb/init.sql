-- Creamos el esquema (opcional, pero organizado)
CREATE SCHEMA IF NOT EXISTS ubicua;

-- 1. TABLA PADRE: Datos comunes a todos los sensores
CREATE TABLE IF NOT EXISTS ubicua.mediciones_base (
    id SERIAL PRIMARY KEY,
    sensor_id VARCHAR(50) NOT NULL,
    sensor_type VARCHAR(50) NOT NULL, -- 'weather', 'traffic_counter', etc.
    street_id VARCHAR(50) NOT NULL,
    timestamp_lectura TIMESTAMP NOT NULL,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    altitude_meters DOUBLE PRECISION,
    district VARCHAR(100),
    neighborhood VARCHAR(100),
    CONSTRAINT unq_lectura_sensor UNIQUE (street_id, sensor_id, timestamp_lectura)
);

-- 2. TABLA HIJA: Estaciones Meteorológicas
CREATE TABLE IF NOT EXISTS ubicua.datos_meteorologicos (
    medicion_id INTEGER PRIMARY KEY,
    temperature_celsius DOUBLE PRECISION,
    humidity_percent DOUBLE PRECISION,
    air_quality_index INTEGER,
    wind_speed_kmh DOUBLE PRECISION,
    wind_direction_degrees INTEGER,
    atmospheric_pressure_hpa DOUBLE PRECISION,
    uv_index INTEGER,
    CONSTRAINT fk_weather_base FOREIGN KEY (medicion_id) 
        REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
);

-- 3. TABLA HIJA: Contadores de Tráfico
CREATE TABLE IF NOT EXISTS ubicua.datos_trafico (
    medicion_id INTEGER PRIMARY KEY,
    vehicle_count INTEGER,
    pedestrian_count INTEGER,
    bicycle_count INTEGER,
    direction VARCHAR(20),
    counter_type VARCHAR(50), -- 'mixed', etc.
    technology VARCHAR(50),   -- 'magnetic', 'camera', etc.
    average_speed_kmh DOUBLE PRECISION,
    occupancy_percentage INTEGER,
    traffic_density VARCHAR(20),
    CONSTRAINT fk_traffic_base FOREIGN KEY (medicion_id) 
        REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
);

-- 4. TABLA HIJA: Semáforos
CREATE TABLE IF NOT EXISTS ubicua.datos_semaforos (
    medicion_id INTEGER PRIMARY KEY,
    current_state VARCHAR(20),      -- 'red', 'green'
    cycle_position_seconds INTEGER,
    time_remaining_seconds INTEGER,
    cycle_duration_seconds INTEGER,
    traffic_light_type VARCHAR(50), -- 'vehicle_only', etc.
    circulation_direction VARCHAR(20),
    pedestrian_waiting BOOLEAN,
    pedestrian_button_pressed BOOLEAN,
    bus_coming BOOLEAN,
    malfunction_detected BOOLEAN,
    cycle_count INTEGER,
    state_changed BOOLEAN,
    last_state_change TIMESTAMP,
    CONSTRAINT fk_traffic_light_base FOREIGN KEY (medicion_id) 
        REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
);

-- 5. TABLA HIJA: Pantallas de Información
CREATE TABLE IF NOT EXISTS ubicua.datos_pantallas (
    medicion_id INTEGER PRIMARY KEY,
    display_status VARCHAR(20),
    current_message TEXT,
    content_type VARCHAR(50),
    brightness_level INTEGER,
    display_type VARCHAR(50),
    display_size_inches DOUBLE PRECISION,
    supports_color BOOLEAN,
    temperature_celsius DOUBLE PRECISION, -- Temperatura interna de la pantalla
    energy_consumption_watts DOUBLE PRECISION,
    last_content_update TIMESTAMP,
    CONSTRAINT fk_display_base FOREIGN KEY (medicion_id) 
        REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
);

