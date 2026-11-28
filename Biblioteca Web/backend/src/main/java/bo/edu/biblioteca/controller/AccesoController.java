package bo.edu.biblioteca.controller;
import bo.edu.biblioteca.dto.request.LoginRequest;
import bo.edu.biblioteca.dto.response.*;
import bo.edu.biblioteca.service.AuthService;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AccesoController {
    private final AuthService auth; private final JwtTokens tokens;
    public AccesoController(AuthService auth,JwtTokens tokens) {this.auth=auth;this.tokens=tokens;}
    @PostMapping("/login") public UsuarioResponse login(@Valid @RequestBody LoginRequest input) {return auth.login(input);}
    @GetMapping("/me") public UsuarioResponse me(@AuthenticationPrincipal Jwt jwt) {return auth.actual(jwt);}
    @PutMapping("/rol") public UsuarioResponse rol(@RequestBody long id,@AuthenticationPrincipal Jwt jwt) {return auth.cambiarRol(jwt,id);}
    @PostMapping("/logout") public Map<String,Object> logout(@AuthenticationPrincipal Jwt jwt) {
        tokens.cerrarTodas(jwt);return ApiResponse.mensaje(200,"Todas las sesiones del usuario fueron cerradas correctamente.");
    }
}
