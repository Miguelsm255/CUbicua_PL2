-- Creamos el esquema (opcional, pero organizado)
CREATE SCHEMA IF NOT EXISTS ubicua;

-- 1. TABLA PADRE: Datos comunes a todos los sensores
CREATE TABLE
    IF NOT EXISTS ubicua.mediciones_base (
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
CREATE TABLE
    IF NOT EXISTS ubicua.datos_meteorologicos (
        medicion_id INTEGER PRIMARY KEY,
        temperature_celsius DOUBLE PRECISION,
        humidity_percent DOUBLE PRECISION,
        air_quality_index INTEGER,
        wind_speed_kmh DOUBLE PRECISION,
        wind_direction_degrees INTEGER,
        atmospheric_pressure_hpa DOUBLE PRECISION,
        uv_index INTEGER,
        CONSTRAINT fk_weather_base FOREIGN KEY (medicion_id) REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
    );

-- 3. TABLA HIJA: Contadores de Tráfico
CREATE TABLE
    IF NOT EXISTS ubicua.datos_trafico (
        medicion_id INTEGER PRIMARY KEY,
        vehicle_count INTEGER,
        pedestrian_count INTEGER,
        bicycle_count INTEGER,
        direction VARCHAR(20),
        counter_type VARCHAR(50), -- 'mixed', etc.
        technology VARCHAR(50), -- 'magnetic', 'camera', etc.
        average_speed_kmh DOUBLE PRECISION,
        occupancy_percentage INTEGER,
        traffic_density VARCHAR(20),
        CONSTRAINT fk_traffic_base FOREIGN KEY (medicion_id) REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
    );

-- 4. TABLA HIJA: Semáforos
CREATE TABLE
    IF NOT EXISTS ubicua.datos_semaforos (
        medicion_id INTEGER PRIMARY KEY,
        current_state VARCHAR(20), -- 'red', 'green'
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
        CONSTRAINT fk_traffic_light_base FOREIGN KEY (medicion_id) REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
    );

-- 5. TABLA HIJA: Pantallas de Información
CREATE TABLE
    IF NOT EXISTS ubicua.datos_pantallas (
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
        CONSTRAINT fk_display_base FOREIGN KEY (medicion_id) REFERENCES ubicua.mediciones_base (id) ON DELETE CASCADE
    );

-- =================================================================================
-- CARGA MASIVA DE DATOS DE PRUEBA (4 Tipos, 2 Días, Múltiples Calles)
-- =================================================================================
-- ---------------------------------------------------------------------------------
-- 1. SEMÁFOROS (TRAFFIC_LIGHT)
-- ---------------------------------------------------------------------------------
-- Día 1: Calle Gran Vía (ST_001) - Sensor 1
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TL_GV_01',
        'traffic_light',
        'ST_001',
        '2025-10-1 08:00:00',
        40.420,
        -3.700,
        650,
        'Centro',
        'Sol'
    );

INSERT INTO
    ubicua.datos_semaforos (
        medicion_id,
        current_state,
        cycle_position_seconds,
        time_remaining_seconds,
        cycle_duration_seconds,
        traffic_light_type,
        circulation_direction,
        pedestrian_waiting,
        pedestrian_button_pressed,
        bus_coming,
        malfunction_detected,
        cycle_count,
        state_changed,
        last_state_change
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TL_GV_01'
                AND timestamp_lectura = '2025-10-1 08:00:00'
        ),
        'red',
        10,
        50,
        60,
        'vehicle',
        'north',
        true,
        true,
        false,
        false,
        10,
        false,
        '2025-10-1 07:59:00'
    );

-- Día 2: Calle Gran Vía (ST_001) - Sensor 1 (Mismo sensor, día siguiente)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TL_GV_01',
        'traffic_light',
        'ST_001',
        '2025-10-2 08:00:00',
        40.420,
        -3.700,
        650,
        'Centro',
        'Sol'
    );

INSERT INTO
    ubicua.datos_semaforos (
        medicion_id,
        current_state,
        cycle_position_seconds,
        time_remaining_seconds,
        cycle_duration_seconds,
        traffic_light_type,
        circulation_direction,
        pedestrian_waiting,
        pedestrian_button_pressed,
        bus_coming,
        malfunction_detected,
        cycle_count,
        state_changed,
        last_state_change
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TL_GV_01'
                AND timestamp_lectura = '2025-10-2 08:00:00'
        ),
        'green',
        5,
        25,
        60,
        'vehicle',
        'north',
        false,
        false,
        true,
        false,
        120,
        true,
        '2025-10-2 07:59:55'
    );

-- Calle Alcalá (ST_002) - Sensor distinto
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TL_ALC_01',
        'traffic_light',
        'ST_002',
        '2025-10-1 09:30:00',
        40.419,
        -3.690,
        640,
        'Salamanca',
        'Recoletos'
    );

INSERT INTO
    ubicua.datos_semaforos (
        medicion_id,
        current_state,
        cycle_position_seconds,
        time_remaining_seconds,
        cycle_duration_seconds,
        traffic_light_type,
        circulation_direction,
        pedestrian_waiting,
        pedestrian_button_pressed,
        bus_coming,
        malfunction_detected,
        cycle_count,
        state_changed,
        last_state_change
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TL_ALC_01'
        ),
        'amber',
        58,
        2,
        60,
        'pedestrian',
        'south',
        false,
        false,
        false,
        false,
        45,
        true,
        '2025-10-1 09:29:00'
    );

-- Calle Castellana (ST_003) - Sensor distinto
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TL_CAS_01',
        'traffic_light',
        'ST_003',
        '2025-10-1 10:00:00',
        40.430,
        -3.680,
        660,
        'Chamberí',
        'Almagro'
    );

INSERT INTO
    ubicua.datos_semaforos (
        medicion_id,
        current_state,
        cycle_position_seconds,
        time_remaining_seconds,
        cycle_duration_seconds,
        traffic_light_type,
        circulation_direction,
        pedestrian_waiting,
        pedestrian_button_pressed,
        bus_coming,
        malfunction_detected,
        cycle_count,
        state_changed,
        last_state_change
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TL_CAS_01'
        ),
        'red',
        20,
        40,
        90,
        'vehicle',
        'north',
        true,
        false,
        false,
        true,
        200,
        false,
        '2025-10-1 09:50:00'
    );

-- ---------------------------------------------------------------------------------
-- 2. CONTADORES DE TRÁFICO (TRAFFIC_COUNTER)
-- ---------------------------------------------------------------------------------
-- Día 1: Calle Gran Vía (ST_001) - Sensor TC_GV_01 (Coincide calle con el semáforo)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TC_GV_01',
        'traffic_counter',
        'ST_001',
        '2025-10-1 18:00:00',
        40.420,
        -3.701,
        650,
        'Centro',
        'Sol'
    );

INSERT INTO
    ubicua.datos_trafico (
        medicion_id,
        vehicle_count,
        pedestrian_count,
        bicycle_count,
        direction,
        counter_type,
        technology,
        average_speed_kmh,
        occupancy_percentage,
        traffic_density
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TC_GV_01'
                AND timestamp_lectura = '2025-10-1 18:00:00'
        ),
        500,
        2000,
        50,
        'both',
        'camera',
        'vision',
        30.5,
        90,
        'high'
    );

-- Día 2: Calle Gran Vía (ST_001)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TC_GV_01',
        'traffic_counter',
        'ST_001',
        '2025-10-2 02:00:00',
        40.420,
        -3.701,
        650,
        'Centro',
        'Sol'
    );

INSERT INTO
    ubicua.datos_trafico (
        medicion_id,
        vehicle_count,
        pedestrian_count,
        bicycle_count,
        direction,
        counter_type,
        technology,
        average_speed_kmh,
        occupancy_percentage,
        traffic_density
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TC_GV_01'
                AND timestamp_lectura = '2025-10-2 02:00:00'
        ),
        20,
        5,
        0,
        'both',
        'camera',
        'vision',
        45.0,
        5,
        'low'
    );

-- Calle Princesa (ST_004)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TC_PRI_01',
        'traffic_counter',
        'ST_004',
        '2025-10-1 12:00:00',
        40.425,
        -3.715,
        630,
        'Moncloa',
        'Argüelles'
    );

INSERT INTO
    ubicua.datos_trafico (
        medicion_id,
        vehicle_count,
        pedestrian_count,
        bicycle_count,
        direction,
        counter_type,
        technology,
        average_speed_kmh,
        occupancy_percentage,
        traffic_density
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TC_PRI_01'
        ),
        150,
        80,
        12,
        'west',
        'loop',
        'induction',
        40.0,
        45,
        'medium'
    );

-- Calle Castellana (ST_003) - Otro sensor en calle repetida
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'TC_CAS_02',
        'traffic_counter',
        'ST_003',
        '2025-10-1 14:00:00',
        40.435,
        -3.685,
        665,
        'Chamberí',
        'Rios Rosas'
    );

INSERT INTO
    ubicua.datos_trafico (
        medicion_id,
        vehicle_count,
        pedestrian_count,
        bicycle_count,
        direction,
        counter_type,
        technology,
        average_speed_kmh,
        occupancy_percentage,
        traffic_density
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'TC_CAS_02'
        ),
        300,
        10,
        5,
        'south',
        'radar',
        'doppler',
        55.5,
        60,
        'medium'
    );

-- ---------------------------------------------------------------------------------
-- 3. METEOROLOGÍA (WEATHER)
-- ---------------------------------------------------------------------------------
-- Día 1: Calle Retiro (ST_005)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'WS_RET_01',
        'weather',
        'ST_005',
        '2025-10-1 15:00:00',
        40.415,
        -3.683,
        660,
        'Retiro',
        'Jerónimos'
    );

INSERT INTO
    ubicua.datos_meteorologicos (
        medicion_id,
        temperature_celsius,
        humidity_percent,
        air_quality_index,
        wind_speed_kmh,
        wind_direction_degrees,
        atmospheric_pressure_hpa,
        uv_index
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'WS_RET_01'
                AND timestamp_lectura = '2025-10-1 15:00:00'
        ),
        15.5,
        45.0,
        30,
        10.5,
        180,
        1013.0,
        4
    );

-- Día 2: Calle Retiro (ST_005)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'WS_RET_01',
        'weather',
        'ST_005',
        '2025-10-2 10:00:00',
        40.415,
        -3.683,
        660,
        'Retiro',
        'Jerónimos'
    );

INSERT INTO
    ubicua.datos_meteorologicos (
        medicion_id,
        temperature_celsius,
        humidity_percent,
        air_quality_index,
        wind_speed_kmh,
        wind_direction_degrees,
        atmospheric_pressure_hpa,
        uv_index
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'WS_RET_01'
                AND timestamp_lectura = '2025-10-2 10:00:00'
        ),
        12.0,
        60.0,
        45,
        15.0,
        270,
        1010.0,
        2
    );

-- Calle Gran Vía (ST_001) - ¡Tercer sensor en esta calle!
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'WS_GV_02',
        'weather',
        'ST_001',
        '2025-10-1 12:00:00',
        40.420,
        -3.702,
        650,
        'Centro',
        'Sol'
    );

INSERT INTO
    ubicua.datos_meteorologicos (
        medicion_id,
        temperature_celsius,
        humidity_percent,
        air_quality_index,
        wind_speed_kmh,
        wind_direction_degrees,
        atmospheric_pressure_hpa,
        uv_index
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'WS_GV_02'
        ),
        18.2,
        30.0,
        85,
        5.0,
        90,
        1015.0,
        5
    );

-- Calle Princesa (ST_004)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'WS_PRI_01',
        'weather',
        'ST_004',
        '2025-10-1 20:00:00',
        40.425,
        -3.715,
        630,
        'Moncloa',
        'Argüelles'
    );

INSERT INTO
    ubicua.datos_meteorologicos (
        medicion_id,
        temperature_celsius,
        humidity_percent,
        air_quality_index,
        wind_speed_kmh,
        wind_direction_degrees,
        atmospheric_pressure_hpa,
        uv_index
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'WS_PRI_01'
        ),
        10.5,
        70.0,
        25,
        20.0,
        360,
        1012.0,
        0
    );

-- ---------------------------------------------------------------------------------
-- 4. PANTALLAS DE INFORMACIÓN (INFORMATION_DISPLAY)
-- ---------------------------------------------------------------------------------
-- Día 1: Calle Castellana (ST_003)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'ID_CAS_01',
        'information_display',
        'ST_003',
        '2025-10-1 09:00:00',
        40.432,
        -3.688,
        662,
        'Chamberí',
        'Almagro'
    );

INSERT INTO
    ubicua.datos_pantallas (
        medicion_id,
        display_status,
        current_message,
        content_type,
        brightness_level,
        display_type,
        display_size_inches,
        supports_color,
        temperature_celsius,
        energy_consumption_watts,
        last_content_update
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'ID_CAS_01'
                AND timestamp_lectura = '2025-10-1 09:00:00'
        ),
        'active',
        'Tráfico Fluido',
        'traffic',
        80,
        'LED',
        55.0,
        true,
        35.0,
        120.5,
        '2025-10-1 08:55:00'
    );

-- Día 2: Calle Castellana (ST_003) - Mensaje cambiado
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'ID_CAS_01',
        'information_display',
        'ST_003',
        '2025-10-2 19:00:00',
        40.432,
        -3.688,
        662,
        'Chamberí',
        'Almagro'
    );

INSERT INTO
    ubicua.datos_pantallas (
        medicion_id,
        display_status,
        current_message,
        content_type,
        brightness_level,
        display_type,
        display_size_inches,
        supports_color,
        temperature_celsius,
        energy_consumption_watts,
        last_content_update
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'ID_CAS_01'
                AND timestamp_lectura = '2025-10-2 19:00:00'
        ),
        'active',
        'Precaución: Lluvia',
        'weather',
        40,
        'LED',
        55.0,
        true,
        28.0,
        90.0,
        '2025-10-2 18:55:00'
    );

-- Calle Alcalá (ST_002)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'ID_ALC_01',
        'information_display',
        'ST_002',
        '2025-10-1 11:00:00',
        40.419,
        -3.692,
        642,
        'Salamanca',
        'Recoletos'
    );

INSERT INTO
    ubicua.datos_pantallas (
        medicion_id,
        display_status,
        current_message,
        content_type,
        brightness_level,
        display_type,
        display_size_inches,
        supports_color,
        temperature_celsius,
        energy_consumption_watts,
        last_content_update
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'ID_ALC_01'
        ),
        'maintenance',
        'Mantenimiento',
        'system',
        0,
        'LCD',
        40.0,
        false,
        20.0,
        5.0,
        '2025-10-1 10:00:00'
    );

-- Calle Retiro (ST_005)
INSERT INTO
    ubicua.mediciones_base (
        sensor_id,
        sensor_type,
        street_id,
        timestamp_lectura,
        latitude,
        longitude,
        altitude_meters,
        district,
        neighborhood
    )
VALUES
    (
        'ID_RET_02',
        'information_display',
        'ST_005',
        '2025-10-1 16:00:00',
        40.416,
        -3.684,
        661,
        'Retiro',
        'Jerónimos'
    );

INSERT INTO
    ubicua.datos_pantallas (
        medicion_id,
        display_status,
        current_message,
        content_type,
        brightness_level,
        display_type,
        display_size_inches,
        supports_color,
        temperature_celsius,
        energy_consumption_watts,
        last_content_update
    )
VALUES
    (
        (
            SELECT
                id
            FROM
                ubicua.mediciones_base
            WHERE
                sensor_id = 'ID_RET_02'
        ),
        'active',
        'Calidad Aire: Buena',
        'environment',
        100,
        'OLED',
        65.0,
        true,
        42.0,
        200.0,
        '2025-10-1 15:55:00'
    );