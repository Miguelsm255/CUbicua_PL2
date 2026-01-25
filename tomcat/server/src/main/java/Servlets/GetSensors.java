package servlets;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import logic.Log;
import logic.Logic;

@WebServlet("/GetSensors")
public class GetSensors extends HttpServlet {
    private static final long serialVersionUID = 1L;

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        
        String streetId = request.getParameter("street_id");
        
        try {
            List<Logic.SensorSummary> sensors = Logic.getSensorsByStreet(streetId);
            String jsonOutput = new Gson().toJson(sensors);
            out.println(jsonOutput);
        } catch (Exception e) {
            Log.log.error("Error in GetSensors servlet: " + e);
            out.println("[]");
        } finally {
            out.close();
        }
    }
}