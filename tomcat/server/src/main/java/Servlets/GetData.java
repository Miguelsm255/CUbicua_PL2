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

/**
 * Servlet encargado de obtener datos de la base de datos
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

    /**
     * Maneja las peticiones GET para obtener datos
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
        Log.log.info("-- Requesting Data --");
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        
        try {
            String dateParam = request.getParameter("date");
            String streetParam = request.getParameter("street_id");
            String sensorParam = request.getParameter("sensor_id");
            String typeParam = request.getParameter("sensor_type");
            String modeParam = request.getParameter("mode");
            
            // Si el modo es "latest", activamos el flag
            boolean onlyLatest = "latest".equals(modeParam);

            // Llamada con 5 argumentos
            java.util.List<Models.SensorMessage> values = Logic.getMeasurements(dateParam, streetParam, sensorParam, typeParam, onlyLatest);
            
            String jsonOutput = new Gson().toJson(values);
            out.println(jsonOutput);
            
        } catch (Exception e) {
            Log.log.error("Exception: " + e);
            out.println("[]");
        } finally {
            out.close();
        }
    }

    /**
     * Maneja las peticiones POST redirigiéndolas a doGet
     * @param request
     * Petición HTTP
     * @param response
     * Respuesta HTTP
     * @throws ServletException
     * Si ocurre un error en el servlet
     * @throws IOException
     * Si ocurre un error de entrada/salida
     */
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        doGet(request, response);
    }
}