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

/**
 * Servlet encargado de activar actuadores manualmente
 */
@WebServlet("/ActivateActuator")
public class ActivateActuator extends HttpServlet {
    
    /**
     * Maneja las peticiones GET
     * @param request
     * Petición HTTP
     * @param response
     * Respuesta HTTP
     * @throws ServletException
     * Si ocurre un error en el servlet
     * @throws IOException
     * Si ocurre un error de entrada/salida
     */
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
            MQTTBroker broker = new MQTTBroker();
            String targetTopic = "sensors/" + streetId + "/" + sensorId + "/tomcat_message";
            String payload = "server_activation";
            
            Log.log.info("Manual activation requested for: " + sensorId + " on topic: " + targetTopic);
            MQTTPublisher.publish(broker, targetTopic, payload);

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