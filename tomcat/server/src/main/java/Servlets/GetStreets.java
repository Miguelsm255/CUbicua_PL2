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

@WebServlet("/GetStreets")
public class GetStreets extends HttpServlet {
    private static final long serialVersionUID = 1L;

    public GetStreets() {
        super();
    }

    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        response.setContentType("application/json;charset=UTF-8");
        PrintWriter out = response.getWriter();
        
        try {
            // 1. Llamamos a la lógica para obtener la lista
            List<String> streets = Logic.getStreets();
            
            // 2. Convertimos a JSON (Ej: ["ST_001", "ST_002", ...])
            String jsonOutput = new Gson().toJson(streets);
            
            // 3. Enviamos respuesta
            out.println(jsonOutput);
            
        } catch (Exception e) {
            Log.log.error("Error in GetStreets servlet: " + e);
            out.println("[]"); // Enviar array vacío en caso de error
        } finally {
            out.close();
        }
    }
}