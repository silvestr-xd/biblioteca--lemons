package bo.edu.biblioteca.controller;

import bo.edu.biblioteca.dto.request.CatalogoRequest;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import bo.edu.biblioteca.service.*;
import bo.edu.biblioteca.service.CatalogoService.Tipo;
import bo.edu.biblioteca.service.GestionSeguridadService.Relacion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seguridad")
public class GestionSeguridadController {
    private final GestionSeguridadService gestion;
    private final CatalogoService catalogo;
    private final NavegacionService nav;
    private final JwtTokens tokens;
    public GestionSeguridadController(GestionSeguridadService gestion,CatalogoService catalogo,NavegacionService nav,JwtTokens tokens){
        this.gestion=gestion;this.catalogo=catalogo;this.nav=nav;this.tokens=tokens;
    }
    private static final String GRUPO="/{grupo:roles|menus}";
    private static final String ASIG="/asignaciones/{modo:menu-procesos|rol-menus|usuario-roles}";
    private Tipo tipo(String grupo){return grupo.equals("roles")?Tipo.ROLES:Tipo.MENUS;}
    private Relacion relacion(String modo){return Relacion.valueOf(modo.replace('-','_').toUpperCase(Locale.ROOT));}
    private void permiso(Jwt jwt,int proceso){nav.proceso(jwt.getSubject(),tokens.rol(jwt),proceso);}
    public record Estado(@NotNull @Min(0) @Max(1) Integer estado){}
    public record Marca(@NotNull(message="Indica si se asigna o se retira el elemento.") Boolean asignado){}
    @GetMapping(GRUPO)
    public Map<String,Object> listar(@PathVariable String grupo,@RequestParam(defaultValue="") String filtro,@RequestParam(defaultValue="1") String estado,@RequestParam(defaultValue="1") int pagina,@AuthenticationPrincipal Jwt jwt){
        var t=tipo(grupo);permiso(jwt,t.proceso());return catalogo.listar(t,filtro,estado,pagina);
    }
    @GetMapping(GRUPO+"/{id}")
    public Map<String,Object> obtener(@PathVariable String grupo,@PathVariable long id,@AuthenticationPrincipal Jwt jwt){
        var t=tipo(grupo);permiso(jwt,t.proceso());return catalogo.respuesta(t,id,"Registro consultado.");
    }
    @PostMapping(GRUPO)
    public Map<String,Object> crear(@PathVariable String grupo,@Valid @RequestBody CatalogoRequest data,@AuthenticationPrincipal Jwt jwt){
        return gestion.guardar(jwt.getSubject(),tokens.rol(jwt),tipo(grupo),null,data);
    }
    @PutMapping(GRUPO+"/{id}")
    public Map<String,Object> modificar(@PathVariable String grupo,@PathVariable long id,@Valid @RequestBody CatalogoRequest data,@AuthenticationPrincipal Jwt jwt){
        return gestion.guardar(jwt.getSubject(),tokens.rol(jwt),tipo(grupo),id,data);
    }
    @PatchMapping(GRUPO+"/{id}/estado")
    public Map<String,Object> estado(@PathVariable String grupo,@PathVariable long id,@Valid @RequestBody Estado data,@AuthenticationPrincipal Jwt jwt){
        return gestion.estado(jwt.getSubject(),tokens.rol(jwt),tipo(grupo),id,data.estado());
    }
    @GetMapping(ASIG+"/origenes")
    public Map<String,Object> origenes(@PathVariable String modo,@RequestParam(defaultValue="") String filtro,@RequestParam(defaultValue="1") int pagina,@AuthenticationPrincipal Jwt jwt){
        var r=relacion(modo);permiso(jwt,r.proceso);return gestion.origenes(r,filtro,pagina);
    }
    @GetMapping(ASIG+"/{id}/destinos")
    public Map<String,Object> destinos(@PathVariable String modo,@PathVariable long id,@RequestParam(defaultValue="") String filtro,@RequestParam(defaultValue="todos") String estado,@RequestParam(defaultValue="1") int pagina,@AuthenticationPrincipal Jwt jwt){
        var r=relacion(modo);permiso(jwt,r.proceso);return gestion.destinos(r,id,filtro,estado,pagina);
    }
    @PutMapping(ASIG+"/{id}/destinos/{destino}")
    public Map<String,Object> marcar(@PathVariable String modo,@PathVariable long id,@PathVariable long destino,@Valid @RequestBody Marca data,@AuthenticationPrincipal Jwt jwt){
        return gestion.asignar(jwt.getSubject(),tokens.rol(jwt),relacion(modo),id,destino,data.asignado());
    }
}
