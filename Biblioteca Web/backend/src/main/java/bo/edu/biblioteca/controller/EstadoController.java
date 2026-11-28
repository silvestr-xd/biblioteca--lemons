package bo.edu.biblioteca.controller;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import bo.edu.biblioteca.dto.response.ApiResponse;

@RestController
public class EstadoController {
    @GetMapping("/api/estado")
    public Map<String, Object> estado() {
        var response = ApiResponse.mensaje(200, "Servidor disponible.");
        response.put("aplicacion", "Biblioteca Lemons");
        response.put("etapa", "Presentación 9");
        return response;
    }
}
