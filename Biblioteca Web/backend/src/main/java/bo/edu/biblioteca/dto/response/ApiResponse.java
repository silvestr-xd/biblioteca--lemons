package bo.edu.biblioteca.dto.response;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.io.IOException;
import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

public final class ApiResponse {
    private ApiResponse() {}
    public static String fecha() { return LocalDate.now(ZoneId.of("America/La_Paz")).toString(); }
    public static Map<String,Object> mensaje(int status, String message) {
        Map<String,Object> result=new LinkedHashMap<>();
        result.put("fecha",fecha()); result.put("estado",status<400?"correcto":"error");
        result.put("mensaje",message); return result;
    }
    public static void error(HttpServletResponse response,int status,String message) throws IOException {
        response.setStatus(status); response.setContentType("application/json"); response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control","no-store");
        response.getWriter().write(JsonMapper.builder().build().writeValueAsString(mensaje(status,message)));
    }
}
