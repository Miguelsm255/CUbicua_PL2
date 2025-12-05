package Models;

import com.google.gson.JsonObject;

/**
 * Clase que representa el mensaje JSON completo que llega por MQTT
 */
public class SensorMessage {
    // Cabecera común 
    public String sensor_id;
    public String sensor_type;
    public String street_id;
    public String timestamp;
    public Location location;
    
    // Usamos JsonObject de Gson para guardar la parte "data" 
    // y procesarla según el tipo de sensor más tarde.
    public JsonObject data; 

    /**
     * Clase interna para representar la ubicación
     */
    public static class Location {
        public double latitude;
        public double longitude;
        public double altitude_meters;
        public String district;
        public String neighborhood;
    }
}