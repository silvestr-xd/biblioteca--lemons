package bo.edu.biblioteca.controller;

import bo.edu.biblioteca.security.jwt.JwtTokens;
import bo.edu.biblioteca.service.*;
import bo.edu.biblioteca.service.CirculacionService.Vista;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/circulacion")
public class CirculacionController {
    private final CirculacionService servicio;
    private final NavegacionService nav;
    private final JwtTokens tokens;
    public CirculacionController(CirculacionService servicio,NavegacionService nav,JwtTokens tokens){
        this.servicio=servicio;this.nav=nav;this.tokens=tokens;
    }
    private void permiso(Jwt jwt,Vista vista){nav.proceso(jwt.getSubject(),tokens.rol(jwt),vista.proceso);}
    public record Prestamo(@NotNull(message="Indica la fecha de la transacción.") LocalDate fecha,
            @NotNull(message="Indica la fecha de inicio.") LocalDate fini,@NotNull(message="Indica la fecha fin.") LocalDate ffin,
            @NotNull @Min(1) @Max(2) Integer tipopres,@NotNull(message="Selecciona el estudiante.") @Positive Long ci,
            @NotEmpty(message="Selecciona al menos un ejemplar.") List<@NotNull @Positive Integer> inventarios){}
    public record Devolucion(@NotNull @Positive Long codp,@NotEmpty(message="Marca los ejemplares devueltos.") List<@NotNull @Positive Integer> inventarios){}
    @GetMapping("/prestamos/opciones") public Map<String,Object> opciones(@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,Vista.PRESTAMOS);return servicio.opciones();
    }
    @GetMapping("/{vista:prestamos|devoluciones|anulaciones}")
    public Map<String,Object> lista(@PathVariable String vista,@AuthenticationPrincipal Jwt jwt,@RequestParam(required=false) LocalDate desde,
            @RequestParam(required=false) LocalDate hasta,@RequestParam(defaultValue="") String estudiante,@RequestParam(required=false) String estado,
            @RequestParam(required=false) Long prestamo,@RequestParam(required=false) Integer inventario,@RequestParam(defaultValue="1") int pagina){
        Vista v=Vista.valueOf(vista.toUpperCase(Locale.ROOT));permiso(jwt,v);
        return servicio.listar(v,desde,hasta,estudiante,estado==null?(v==Vista.DEVOLUCIONES?"prestados":"1"):estado,prestamo,inventario,pagina);
    }
    @GetMapping("/{vista:prestamos|devoluciones|anulaciones}/{id:[0-9]+}")
    public Map<String,Object> detalle(@PathVariable String vista,@PathVariable long id,@AuthenticationPrincipal Jwt jwt){
        Vista v=Vista.valueOf(vista.toUpperCase(Locale.ROOT));permiso(jwt,v);return servicio.detalle(v,id);
    }
    @PostMapping("/prestamos") public Map<String,Object> prestar(@Valid @RequestBody Prestamo p,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,Vista.PRESTAMOS);return servicio.prestar(p.fecha(),p.fini(),p.ffin(),p.tipopres(),p.ci(),p.inventarios(),jwt.getSubject());
    }
    @PatchMapping("/prestamos/{id}/anular") public Map<String,Object> baja(@PathVariable long id,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,Vista.PRESTAMOS);return servicio.anularPrestamo(id);
    }
    @PostMapping("/devoluciones") public Map<String,Object> devolver(@Valid @RequestBody Devolucion d,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,Vista.DEVOLUCIONES);return servicio.devolver(d.codp(),d.inventarios(),jwt.getSubject());
    }
    @PatchMapping("/devoluciones/{id}/anular") public Map<String,Object> anular(@PathVariable long id,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,Vista.ANULACIONES);return servicio.anularDevolucion(id);
    }
}
