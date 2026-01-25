package logic;

import Database.ConectionDDBB;
import Models.SensorMessage;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.sql.*;
import mqtt.MQTTBroker;      
import mqtt.MQTTPublisher;   
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Clase encargada de la lógica de negocio de la aplicación
 */
public class Logic {
    
    private static final Logger logger = Log.log; 

    /**
     * Guarda un mensaje recibido en la base de datos
     * @param jsonPayload
     * Mensaje en formato JSON
     */
    public static void saveMessage(String jsonPayload) {
        // 1. VALIDACIÓN PREVIA DEL JSON
        // Si el mensaje es nulo o NO empieza por llave {, asumimos que no es un JSON válido
        // (por ejemplo, es un comando de texto como "bus_coming" o "test").
        // En este caso, hacemos un return inmediato y NO hacemos nada.
        if (jsonPayload == null || !jsonPayload.trim().startsWith("{")) {
            return; 
        }

        ConectionDDBB conector = new ConectionDDBB();
        Connection con = null;
        SensorMessage message = null;
        
        try {
            // Parseamos el JSON
            Gson gson = new Gson();
            message = gson.fromJson(jsonPayload, SensorMessage.class);

            con = conector.obtainConnection(false); 
            
            int generatedId = insertParentTable(con, message);
            
            if (generatedId != -1) {
                insertChildTable(con, generatedId, message.sensor_type, message.data);
                
                con.commit();
                logger.info("Transaction committed successfully for sensor: " + message.sensor_id);
                
                // Actuadores
                checkActuators(message);
                
            } else {
                con.rollback();
                logger.error("Failed to insert into parent table, rolling back.");
            }

        } catch (JsonSyntaxException je) {
            // Si empieza por { pero el JSON está mal formado
            // ponemos un warning.
            logger.warn("Received malformed JSON, ignoring: " + je.getMessage());
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                String sensorId = (message != null) ? message.sensor_id : "Desconocido";
                logger.warn("Lectura duplicada descartada para el sensor: " + sensorId);
                if (con != null) { try { con.rollback(); } catch (SQLException ex) {} }
            } else {
                logger.error("Error SQL crítico: " + e.getMessage());
                if (con != null) { try { con.rollback(); } catch (SQLException ex) {} }
            }
        } catch (Exception e) {
            logger.error("Error processing message: " + e.getMessage());
            if (con != null) {
                try { con.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        } finally {
            conector.closeConnection(con);
        }
    }

    // --- Obtener lista de calles únicas ---
    public static java.util.List<String> getStreets() {
        java.util.List<String> streets = new java.util.ArrayList<>();
        ConectionDDBB conector = new ConectionDDBB();
        Connection con = conector.obtainConnection(true);

        // Seleccionamos los IDs de calle distintos que tengan mediciones
        String sql = "SELECT DISTINCT street_id FROM ubicua.mediciones_base ORDER BY street_id ASC";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                // Añadimos cada calle a la lista
                streets.add(rs.getString("street_id"));
            }
        } catch (SQLException e) {
            logger.error("Error getting streets: " + e);
        } finally {
            conector.closeConnection(con);
        }
        return streets;
    }

    // Clase auxiliar interna para devolver ID y TIPO
    public static class SensorSummary {
        public String sensor_id;
        public String sensor_type;
        public SensorSummary(String id, String type) {
            this.sensor_id = id;
            this.sensor_type = type;
        }
    }

    // --- Obtener sensores por calle ---
    public static java.util.List<SensorSummary> getSensorsByStreet(String streetId) {
        java.util.List<SensorSummary> sensors = new java.util.ArrayList<>();
        ConectionDDBB conector = new ConectionDDBB();
        Connection con = conector.obtainConnection(true);

        String sql = "SELECT DISTINCT sensor_id, sensor_type FROM ubicua.mediciones_base WHERE street_id = ? ORDER BY sensor_id ASC";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, streetId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                sensors.add(new SensorSummary(
                    rs.getString("sensor_id"),
                    rs.getString("sensor_type")
                ));
            }
        } catch (SQLException e) {
            logger.error("Error getting sensors for street " + streetId + ": " + e);
        } finally {
            conector.closeConnection(con);
        }
        return sensors;
    }

    /**
     * Inserta los datos comunes en la tabla padre
     * @param con
     * Conexión con la base de datos
     * @param msg
     * Mensaje del sensor
     * @return
     * Identificador generado
     * @throws SQLException
     * Si ocurre un error SQL
     */
    private static int insertParentTable(Connection con, SensorMessage msg) throws SQLException {
        String sql = "INSERT INTO ubicua.mediciones_base " +
                     "(sensor_id, sensor_type, street_id, timestamp_lectura, latitude, longitude, altitude_meters, district, neighborhood) " +
                     "VALUES (?, ?, ?, ?::timestamp, ?, ?, ?, ?, ?) RETURNING id"; 

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, msg.sensor_id);
            ps.setString(2, msg.sensor_type);
            ps.setString(3, msg.street_id);
            
            // Corrección de fecha (quita T y Z)
            String cleanTime = msg.timestamp.replace("T", " ").replace("Z", "");
            ps.setString(4, cleanTime); 
            
            ps.setDouble(5, msg.location.latitude);
            ps.setDouble(6, msg.location.longitude);
            ps.setDouble(7, msg.location.altitude_meters);
            ps.setString(8, msg.location.district);
            ps.setString(9, msg.location.neighborhood);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        return -1;
    }

    /**
     * Inserta los datos específicos en la tabla hija correspondiente
     * @param con
     * Conexión con la base de datos
     * @param id
     * Identificador de la medición
     * @param type
     * Tipo de sensor
     * @param data
     * Datos específicos del sensor
     * @throws SQLException
     * Si ocurre un error SQL
     */
    private static void insertChildTable(Connection con, int id, String type, JsonObject data) throws SQLException {
        String sql = "";
        PreparedStatement ps = null;

        switch (type) {
            case "weather":
                sql = "INSERT INTO ubicua.datos_meteorologicos VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
                ps = con.prepareStatement(sql);
                ps.setInt(1, id);
                ps.setDouble(2, data.get("temperature_celsius").getAsDouble());
                ps.setDouble(3, data.get("humidity_percent").getAsDouble());
                ps.setInt(4, data.get("air_quality_index").getAsInt());
                ps.setDouble(5, data.get("wind_speed_kmh").getAsDouble());
                ps.setInt(6, data.get("wind_direction_degrees").getAsInt());
                ps.setDouble(7, data.get("atmospheric_pressure_hpa").getAsDouble());
                ps.setInt(8, data.get("uv_index").getAsInt());
                break;

            case "traffic_counter":
                sql = "INSERT INTO ubicua.datos_trafico VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                ps = con.prepareStatement(sql);
                ps.setInt(1, id);
                ps.setInt(2, data.get("vehicle_count").getAsInt());
                ps.setInt(3, data.get("pedestrian_count").getAsInt());
                ps.setInt(4, data.get("bicycle_count").getAsInt());
                ps.setString(5, data.get("direction").getAsString());
                ps.setString(6, data.get("counter_type").getAsString());
                ps.setString(7, data.get("technology").getAsString());
                ps.setDouble(8, data.get("average_speed_kmh").getAsDouble());
                ps.setInt(9, data.get("occupancy_percentage").getAsInt());
                ps.setString(10, data.get("traffic_density").getAsString());
                break;
                
            case "traffic_light":
                sql = "INSERT INTO ubicua.datos_semaforos VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                ps = con.prepareStatement(sql);
                ps.setInt(1, id); 
                ps.setString(2, data.get("current_state").getAsString());
                ps.setInt(3, data.get("cycle_position_seconds").getAsInt());
                ps.setInt(4, data.get("time_remaining_seconds").getAsInt());
                ps.setInt(5, data.get("cycle_duration_seconds").getAsInt());
                ps.setString(6, data.get("traffic_light_type").getAsString());
                ps.setString(7, data.get("circulation_direction").getAsString());
                ps.setBoolean(8, data.get("pedestrian_waiting").getAsBoolean());
                ps.setBoolean(9, data.get("pedestrian_button_pressed").getAsBoolean());
                ps.setBoolean(10, data.has("bus_coming") && data.get("bus_coming").getAsBoolean());
                ps.setBoolean(11, data.get("malfunction_detected").getAsBoolean());
                ps.setInt(12, data.get("cycle_count").getAsInt());
                ps.setBoolean(13, data.get("state_changed").getAsBoolean());
                
                String lastStateTime = data.get("last_state_change").getAsString().replace("T", " ").replace("Z", "");
                ps.setTimestamp(14, java.sql.Timestamp.valueOf(lastStateTime));
                break;
            
            case "information_display":
                sql = "INSERT INTO ubicua.datos_pantallas VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                ps = con.prepareStatement(sql);
                ps.setInt(1, id);
                ps.setString(2, data.get("display_status").getAsString());
                ps.setString(3, data.get("current_message").getAsString());
                ps.setString(4, data.get("content_type").getAsString());
                ps.setInt(5, data.get("brightness_level").getAsInt());
                ps.setString(6, data.get("display_type").getAsString());
                ps.setDouble(7, data.get("display_size_inches").getAsDouble());
                ps.setBoolean(8, data.get("supports_color").getAsBoolean());
                ps.setDouble(9, data.get("temperature_celsius").getAsDouble());
                ps.setDouble(10, data.get("energy_consumption_watts").getAsDouble());
                
                String lastContentTime = data.get("last_content_update").getAsString().replace("T", " ").replace("Z", "");
                ps.setTimestamp(11, java.sql.Timestamp.valueOf(lastContentTime));
                break;
            
            default:
                logger.warn("Unknown sensor type: " + type);
                return;
        }

        if (ps != null) {
            ps.executeUpdate();
            ps.close();
        }
    }

    /**
     * Obtiene las mediciones de la base de datos aplicando filtros
     * @param dateStr
     * Fecha de la medición
     * @param streetId
     * Identificador de la calle
     * @param sensorId
     * Identificador del sensor
     * @param sensorType
     * Tipo de sensor
     * @param onlyLatest
     * Si solo se debe obtener la última medición
     * @return
     * Lista de mensajes de sensores
     */
    public static java.util.List<SensorMessage> getMeasurements(String dateStr, String streetId, String sensorId, String sensorType, boolean onlyLatest) {
        java.util.List<SensorMessage> lista = new java.util.ArrayList<>();
        ConectionDDBB conector = new ConectionDDBB();
        Connection con = conector.obtainConnection(true);

        StringBuilder sql = new StringBuilder("SELECT ");
        
        if (onlyLatest) {
            sql.append("DISTINCT ON (b.sensor_id) ");
        }
        
        sql.append("* FROM ubicua.mediciones_base b " +
                   "LEFT JOIN ubicua.datos_meteorologicos m ON b.id = m.medicion_id " +
                   "LEFT JOIN ubicua.datos_trafico t ON b.id = t.medicion_id " +
                   "LEFT JOIN ubicua.datos_semaforos s ON b.id = s.medicion_id " +
                   "LEFT JOIN ubicua.datos_pantallas p ON b.id = p.medicion_id " +
                   "WHERE 1=1 ");


        // --- LÓGICA DE FILTROS ---
        
        // 1. FILTRO DE FECHA: 
        // Solo se aplica si estamos en modo Histórico (!onlyLatest) Y si hay fecha escrita.
        boolean applyDateFilter = !onlyLatest && (dateStr != null && !dateStr.isEmpty());
        
        if (applyDateFilter) {
            sql.append(" AND DATE(b.timestamp_lectura) = ?::date");
        }

        // 2. Resto de filtros (Calle, Sensor, Tipo)
        if (streetId != null && !streetId.isEmpty()) {
            sql.append(" AND b.street_id = ?");
        }
        if (sensorId != null && !sensorId.isEmpty()) {
            sql.append(" AND b.sensor_id = ?");
        }
        if (sensorType != null && !sensorType.isEmpty()) {
            sql.append(" AND b.sensor_type = ?");
        }

        // --- ORDENACIÓN ---
        if (onlyLatest) {
            sql.append(" ORDER BY b.sensor_id, b.timestamp_lectura DESC");
        } else {
            // Histórico normal: Lo más nuevo arriba
            sql.append(" ORDER BY b.timestamp_lectura DESC");
        }

        try (PreparedStatement ps = con.prepareStatement(sql.toString())) {
            
            // Asignación dinámica de parámetros (depende de qué filtros estén activos)
            int index = 1;
            
            if (applyDateFilter) {
                ps.setString(index++, dateStr);
            }
            if (streetId != null && !streetId.isEmpty()) {
                ps.setString(index++, streetId);
            }
            if (sensorId != null && !sensorId.isEmpty()) {
                ps.setString(index++, sensorId);
            }
            if (sensorType != null && !sensorType.isEmpty()) {
                ps.setString(index++, sensorType);
            }

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                SensorMessage msg = new SensorMessage();
                
                // 1. Datos Comunes (Tabla Padre)
                msg.sensor_id = rs.getString("sensor_id");
                msg.sensor_type = rs.getString("sensor_type");
                msg.street_id = rs.getString("street_id");
                msg.timestamp = rs.getTimestamp("timestamp_lectura").toString();
                
                msg.location = new SensorMessage.Location();
                msg.location.latitude = rs.getDouble("latitude");
                msg.location.longitude = rs.getDouble("longitude");
                msg.location.altitude_meters = rs.getDouble("altitude_meters");
                msg.location.district = rs.getString("district");
                msg.location.neighborhood = rs.getString("neighborhood");
                
                // 2. Datos Específicos (Tablas Hijas)
                JsonObject dataJson = new JsonObject();
                
                switch (msg.sensor_type) {
                    case "traffic_light":
                        dataJson.addProperty("current_state", rs.getString("current_state"));
                        dataJson.addProperty("cycle_position_seconds", rs.getInt("cycle_position_seconds"));
                        dataJson.addProperty("time_remaining_seconds", rs.getInt("time_remaining_seconds"));
                        dataJson.addProperty("cycle_duration_seconds", rs.getInt("cycle_duration_seconds"));
                        dataJson.addProperty("traffic_light_type", rs.getString("traffic_light_type"));
                        dataJson.addProperty("circulation_direction", rs.getString("circulation_direction"));
                        dataJson.addProperty("pedestrian_waiting", rs.getBoolean("pedestrian_waiting"));
                        dataJson.addProperty("pedestrian_button_pressed", rs.getBoolean("pedestrian_button_pressed"));
                        dataJson.addProperty("bus_coming", rs.getBoolean("bus_coming"));
                        dataJson.addProperty("malfunction_detected", rs.getBoolean("malfunction_detected"));
                        dataJson.addProperty("cycle_count", rs.getInt("cycle_count"));
                        dataJson.addProperty("state_changed", rs.getBoolean("state_changed"));
                        if (rs.getTimestamp("last_state_change") != null)
                             dataJson.addProperty("last_state_change", rs.getTimestamp("last_state_change").toString());
                        break;

                    case "traffic_counter":
                        dataJson.addProperty("vehicle_count", rs.getInt("vehicle_count"));
                        dataJson.addProperty("pedestrian_count", rs.getInt("pedestrian_count"));
                        dataJson.addProperty("bicycle_count", rs.getInt("bicycle_count"));
                        dataJson.addProperty("direction", rs.getString("direction"));
                        dataJson.addProperty("counter_type", rs.getString("counter_type"));
                        dataJson.addProperty("technology", rs.getString("technology"));
                        dataJson.addProperty("average_speed_kmh", rs.getDouble("average_speed_kmh"));
                        dataJson.addProperty("occupancy_percentage", rs.getInt("occupancy_percentage"));
                        dataJson.addProperty("traffic_density", rs.getString("traffic_density"));
                        break;

                    case "weather":
                        dataJson.addProperty("temperature_celsius", rs.getDouble("temperature_celsius"));
                        dataJson.addProperty("humidity_percent", rs.getDouble("humidity_percent"));
                        dataJson.addProperty("air_quality_index", rs.getInt("air_quality_index"));
                        dataJson.addProperty("wind_speed_kmh", rs.getDouble("wind_speed_kmh"));
                        dataJson.addProperty("wind_direction_degrees", rs.getInt("wind_direction_degrees"));
                        dataJson.addProperty("atmospheric_pressure_hpa", rs.getDouble("atmospheric_pressure_hpa"));
                        dataJson.addProperty("uv_index", rs.getInt("uv_index"));
                        break;

                    case "information_display":
                        dataJson.addProperty("display_status", rs.getString("display_status"));
                        dataJson.addProperty("current_message", rs.getString("current_message"));
                        dataJson.addProperty("content_type", rs.getString("content_type"));
                        dataJson.addProperty("brightness_level", rs.getInt("brightness_level"));
                        dataJson.addProperty("display_type", rs.getString("display_type"));
                        dataJson.addProperty("display_size_inches", rs.getDouble("display_size_inches"));
                        dataJson.addProperty("supports_color", rs.getBoolean("supports_color"));
                        dataJson.addProperty("temperature_celsius", rs.getDouble("temperature_celsius"));
                        dataJson.addProperty("energy_consumption_watts", rs.getDouble("energy_consumption_watts"));
                        if (rs.getTimestamp("last_content_update") != null)
                            dataJson.addProperty("last_content_update", rs.getTimestamp("last_content_update").toString());
                        break;
                }
                
                msg.data = dataJson; 
                lista.add(msg);
            }
        } catch (SQLException e) {
            logger.error("Error getting data: " + e);
        } finally {
            conector.closeConnection(con);
        }
        return lista;
    }

    // --- LÓGICA DE ACTUADORES ---
    /**
     * ES: Comprueba si es necesario activar algún actuador
     * EN: Checks if any actuator needs to be activated
     * @param msg
     * ES: Mensaje del sensor
     * EN: Sensor message
     */
    private static void checkActuators(SensorMessage msg) {
        try {
            if ("traffic_light".equals(msg.sensor_type)) {
                
                MQTTBroker broker = new MQTTBroker(); 
                String targetTopic = "sensors/" + msg.street_id + "/" + msg.sensor_id + "/tomcat_message";
                
                if (msg.data.has("bus_coming") && msg.data.get("bus_coming").getAsBoolean()) {
                    logger.info("Bus detected on " + msg.sensor_id + "! Sending signal.");
                    MQTTPublisher.publish(broker, targetTopic, "bus_coming");
                }

                if (msg.data.has("pedestrian_button_pressed") && msg.data.get("pedestrian_button_pressed").getAsBoolean()) {
                    logger.info("Pedestrian button pressed on " + msg.sensor_id + "! Sending signal.");
                    MQTTPublisher.publish(broker, targetTopic, "pedestrian_button_pressed");
                }
            }
        } catch (Exception e) {
            logger.error("Error in actuator logic: " + e.getMessage());
        }
    }
}