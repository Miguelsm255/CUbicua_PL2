package logic;

import Database.ConectionDDBB;
import Models.SensorMessage;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import java.sql.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Logic {
    
    // Usamos el logger que ya tienes definido
    private static final Logger logger = Log.log; 

    public static void saveMessage(String jsonPayload) {
        ConectionDDBB conector = new ConectionDDBB();
        Connection con = null;
        
        try {
            // 1. Parsear el JSON recibido a nuestro Objeto Java
            Gson gson = new Gson();
            SensorMessage message = gson.fromJson(jsonPayload, SensorMessage.class);

            // 2. Obtener conexión
            con = conector.obtainConnection(false); // IMPORTANTE: false para manejar la transacción manualmente
            
            // 3. Insertar en la TABLA PADRE (mediciones_base) y obtener el ID generado
            int generatedId = insertParentTable(con, message);
            
            if (generatedId != -1) {
                // 4. Insertar en la TABLA HIJA correspondiente según el tipo [cite: 33]
                insertChildTable(con, generatedId, message.sensor_type, message.data);
                
                // Si todo va bien, confirmamos los cambios
                con.commit();
                logger.info("Transaction committed successfully for sensor: " + message.sensor_id);
            } else {
                con.rollback();
                logger.error("Failed to insert into parent table, rolling back.");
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

    private static int insertParentTable(Connection con, SensorMessage msg) throws SQLException {
        String sql = "INSERT INTO ubicua.mediciones_base " +
                     "(sensor_id, sensor_type, street_id, timestamp_lectura, latitude, longitude, altitude_meters, district, neighborhood) " +
                     "VALUES (?, ?, ?, ?::timestamp, ?, ?, ?, ?, ?) RETURNING id"; 
                     // Nota: ?::timestamp es cast de Postgres si el string viene en ISO8601

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, msg.sensor_id);
            ps.setString(2, msg.sensor_type);
            ps.setString(3, msg.street_id);
            // Convertimos el string ISO8601 a formato compatible o dejamos que Postgres haga el cast
            ps.setString(4, msg.timestamp.replace("T", " ")); 
            ps.setDouble(5, msg.location.latitude);
            ps.setDouble(6, msg.location.longitude);
            ps.setDouble(7, msg.location.altitude_meters);
            ps.setString(8, msg.location.district);
            ps.setString(9, msg.location.neighborhood);

            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1); // Devolvemos el ID generado
            }
        }
        return -1;
    }

    private static void insertChildTable(Connection con, int id, String type, JsonObject data) throws SQLException {
        String sql = "";
        PreparedStatement ps = null;

        // Seleccionamos la query según el tipo de sensor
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
				sql = "INSERT INTO ubicua.datos_semaforos VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
				ps = con.prepareStatement(sql);
				ps.setString(1, data.get("current_state").getAsString());
				ps.setInt(2, data.get("cycle_position_seconds").getAsInt());
				ps.setInt(3, data.get("time_remaining_seconds").getAsInt());
				ps.setInt(4, data.get("cycle_duration_seconds").getAsInt());
				ps.setString(5, data.get("traffic_light_type").getAsString());
				ps.setString(6, data.get("circulation_direction").getAsString());
				ps.setBoolean(7, data.get("pedestrian_waiting").getAsBoolean());
				ps.setBoolean(8, data.get("pedestrian_button_pressed").getAsBoolean());
				ps.setBoolean(9, data.get("bus_coming").getAsBoolean());
				ps.setBoolean(10, data.get("malfunction_detected").getAsBoolean());
				ps.setInt(11, data.get("cycle_count").getAsInt());
				ps.setBoolean(12, data.get("state_changed").getAsBoolean());
				ps.setTimestamp(13, java.sql.Timestamp.valueOf(data.get("last_state_change").getAsString().replace("T", " ")));
				break;
			
			case "information_display":
				sql = "INSERT INTO ubicua.datos_pantallas VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
				ps = con.prepareStatement(sql);
				ps.setString(1, data.get("display_status").getAsString());
				ps.setString(2, data.get("current_message").getAsString());
				ps.setString(3, data.get("content_type").getAsString());
				ps.setInt(4, data.get("brightness_level").getAsInt());
				ps.setString(5, data.get("display_type").getAsString());
				ps.setFloat(6, data.get("display_size_inches").getAsFloat());
				ps.setBoolean(7, data.get("supports_color").getAsBoolean());
				ps.setFloat(8, data.get("temperature_celsius").getAsFloat());
				ps.setFloat(9, data.get("energy_consumption_watts").getAsFloat());
				ps.setTimestamp(10, java.sql.Timestamp.valueOf(data.get("last_content_update").getAsString().replace("T", " ")));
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
    
    // Mantén el método getDataFromDB antiguo si quieres, o actualízalo para leer de las nuevas tablas.
}