package bo.edu.biblioteca.controller;
import bo.edu.biblioteca.dto.response.ApiResponse;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import bo.edu.biblioteca.service.NavegacionService;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/navegacion")
public class NavegacionController {
    private final NavegacionService nav;private final JwtTokens tokens;
    public NavegacionController(NavegacionService nav,JwtTokens tokens) {this.nav=nav;this.tokens=tokens;}
    @GetMapping("/procesos/{id}") public Map<String,Object> proceso(@PathVariable long id,@AuthenticationPrincipal Jwt jwt) {
        var process=nav.proceso(jwt.getSubject(),tokens.rol(jwt),id);
        var result=ApiResponse.mensaje(200,"Acceso al enlace autorizado.");result.put("proceso",process);
        result.put("implementado",id==4 || id>=6 && id<=20);return result;
    }
}
