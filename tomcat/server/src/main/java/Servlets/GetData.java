package servlets;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import logic.Log;
import logic.Logic;
import logic.Measurement;

/**
 * Servlet implementation class GetData
 */
@WebServlet("/GetData")
public class GetData extends HttpServlet {
	private static final long serialVersionUID = 1L;
       
    /**
     * @see HttpServlet#HttpServlet()
     */
    public GetData() {
        super();
    }

    /**
     * @see HttpServlet#doGet(HttpServletRequest request, HttpServletResponse response)
     */
    // protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
    //     Log.log.info("--Set new value into the DB--");
    //     response.setContentType("text/html;charset=UTF-8");
    //     PrintWriter out = response.getWriter();
    //     try 
    //     {
    //         ArrayList<Measurement> values =Logic.getDataFromDB();
    //         String jsonMeasurements = new Gson().toJson(values);
    //         Log.log.info("Values=>" + jsonMeasurements);
    //         out.println(jsonMeasurements);
    //     } catch (NumberFormatException nfe) 
    //     {
    //         out.println("-1");
    //         Log.log.error("Number Format Exception: " + nfe);
    //     } catch (IndexOutOfBoundsException iobe) 
    //     {
    //         out.println("-1");
    //         Log.log.error("Index out of bounds Exception: " + iobe);
    //     } catch (Exception e) 
    //     {
    //         out.println("-1");
    //         Log.log.error("Exception: " + e);
    //     } finally 
    //     {
    //         out.close();
    //     }
    // }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        Log.log.info("-- Requesting Data from DB --");
        response.setContentType("application/json;charset=UTF-8"); // Mejor json que html
        PrintWriter out = response.getWriter();
        
        try {
            // 1. Leemos la fecha de los parámetros (ej: http://.../GetData?date=2025-09-18)
            String dateParam = request.getParameter("date");
            
            // Si no envían fecha, usamos una por defecto o la actual
            if (dateParam == null || dateParam.isEmpty()) {
                dateParam = "2025-09-18"; // Fecha de los ejemplos del PDF
            }

            // 2. Llamamos a la lógica
            java.util.List<Models.SensorMessage> values = Logic.getMeasurementsByDate(dateParam);
            
            // 3. Convertimos a JSON y enviamos
            String jsonOutput = new Gson().toJson(values);
            Log.log.info("Sending " + values.size() + " records.");
            out.println(jsonOutput);
            
        } catch (Exception e) {
            Log.log.error("Exception in GetData: " + e);
            out.println("{\"error\": \"Error interno del servidor\"}");
        } finally {
            out.close();
        }
    }

    /**
     * @see HttpServlet#doPost(HttpServletRequest request, HttpServletResponse response)
     */
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
}