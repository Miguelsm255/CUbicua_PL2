package servlets;

import java.io.IOException;
import java.io.PrintWriter;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import logic.Log;
import mqtt.MQTTBroker;
import mqtt.MQTTPublisher;

@WebServlet("/ActivateActuator")
public class ActivateActuator extends HttpServlet {
    
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        
        String sensorId = request.getParameter("sensor_id");
        String streetId = request.getParameter("street_id");
        
        if (sensorId == null || streetId == null) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.println("{\"status\": \"error\", \"message\": \"Faltan parámetros (sensor_id, street_id)\"}");
            return;
        }

        try {
            // 1. Configurar el Broker
            MQTTBroker broker = new MQTTBroker();
            
            // 2. Construir el topic dinámico
            String targetTopic = "sensors/" + streetId + "/" + sensorId + "/tomcat_message";
            
            // 3. Publicar el mensaje
            String payload = "server_activation";
            
            Log.log.info("Manual activation requested for: " + sensorId + " on topic: " + targetTopic);
            MQTTPublisher.publish(broker, targetTopic, payload);
            
            // 4. Responder al frontend
            out.println("{\"status\": \"success\", \"message\": \"Orden enviada a " + sensorId + "\"}");
            
        } catch (Exception e) {
            Log.log.error("Error activating actuator: " + e.getMessage());
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.println("{\"status\": \"error\", \"message\": \"Error interno MQTT\"}");
        } finally {
            out.close();
        }
    }
}