package bo.edu.biblioteca.controller;

import bo.edu.biblioteca.service.CirculacionService;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mis-prestamos")
public class MisPrestamosController {
    private final CirculacionService servicio;

    public MisPrestamosController(CirculacionService servicio) {
        this.servicio = servicio;
    }

    @GetMapping
    public Map<String,Object> listar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="1") int pagina) {
        return servicio.misPrestamos(jwt.getSubject(),pagina);
    }

    @GetMapping("/{id}")
    public Map<String,Object> detalle(@AuthenticationPrincipal Jwt jwt,@PathVariable long id) {
        return servicio.miPrestamo(jwt.getSubject(),id);
    }
}
