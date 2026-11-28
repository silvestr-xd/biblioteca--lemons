package bo.edu.biblioteca.controller;

import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import bo.edu.biblioteca.dto.request.AutorRequest;
import bo.edu.biblioteca.dto.request.CatalogoRequest;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import bo.edu.biblioteca.service.CatalogoService;
import bo.edu.biblioteca.service.CatalogoService.Tipo;
import bo.edu.biblioteca.service.NavegacionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/catalogo")
public class CatalogoController {
    private final CatalogoService catalogo;
    private final NavegacionService nav;
    private final JwtTokens tokens;
    public CatalogoController(CatalogoService catalogo,NavegacionService nav,JwtTokens tokens) {
        this.catalogo=catalogo;this.nav=nav;this.tokens=tokens;
    }
    private Tipo permiso(Jwt jwt,String grupo) {
        var tipo=catalogo.tipo(grupo);
        nav.proceso(jwt.getSubject(),tokens.rol(jwt),tipo.proceso());
        return tipo;
    }
    @GetMapping("/{grupo}")
    public Map<String,Object> listar(@PathVariable String grupo,@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="") String filtro,@RequestParam(defaultValue="1") String estado,
            @RequestParam(defaultValue="1") int pagina) {
        return catalogo.listar(permiso(jwt,grupo),filtro,estado,pagina);
    }
    @GetMapping("/{grupo}/{id}")
    public Map<String,Object> obtener(@PathVariable String grupo,@PathVariable long id,@AuthenticationPrincipal Jwt jwt) {
        return catalogo.respuesta(permiso(jwt,grupo),id,"Datos consultados correctamente.");
    }
    @PostMapping("/{grupo:areas|editoriales|tipos}")
    public Map<String,Object> crear(@PathVariable String grupo,@Valid @RequestBody CatalogoRequest data,@AuthenticationPrincipal Jwt jwt) {
        return catalogo.guardar(permiso(jwt,grupo),null,data);
    }
    @PutMapping("/{grupo:areas|editoriales|tipos}/{id}")
    public Map<String,Object> modificar(@PathVariable String grupo,@PathVariable long id,
            @Valid @RequestBody CatalogoRequest data,@AuthenticationPrincipal Jwt jwt) {
        return catalogo.guardar(permiso(jwt,grupo),id,data);

        

    }
    @PostMapping("/autores")
    public Map<String,Object> crearAutor(@Valid @RequestBody AutorRequest data,@AuthenticationPrincipal Jwt jwt) {
        permiso(jwt,"autores");return catalogo.guardarAutor(null,data);
    }
    @PutMapping("/autores/{id}")
    public Map<String,Object> modificarAutor(@PathVariable long id,@Valid @RequestBody AutorRequest data,@AuthenticationPrincipal Jwt jwt) {
        permiso(jwt,"autores");return catalogo.guardarAutor(id,data);
    }
    public record EstadoRequest(
            @NotNull(message="Indica el estado del registro.")
            @Min(value=0,message="El estado debe ser 0 (baja) o 1 (activo).")
            @Max(value=1,message="El estado debe ser 0 (baja) o 1 (activo).") Integer estado) {}
    @PatchMapping("/{grupo}/{id}/estado")
    public Map<String,Object> estado(@PathVariable String grupo,@PathVariable long id,
            @Valid @RequestBody EstadoRequest data,@AuthenticationPrincipal Jwt jwt) {
        return catalogo.estado(permiso(jwt,grupo),id,data.estado());
    }
}
