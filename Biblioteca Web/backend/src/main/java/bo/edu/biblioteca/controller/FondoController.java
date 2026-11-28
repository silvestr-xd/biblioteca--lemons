package bo.edu.biblioteca.controller;

import bo.edu.biblioteca.dto.request.TextoRequest;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import bo.edu.biblioteca.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class FondoController {
    private final NavegacionService nav;
    private final JwtTokens tokens;
    private final TextosService textos;
    private final EjemplaresService ejemplares;
    private final DocumentosService docs;
    public FondoController(NavegacionService nav,JwtTokens tokens,TextosService textos,EjemplaresService ejemplares,DocumentosService docs){
        this.nav=nav;this.tokens=tokens;this.textos=textos;this.ejemplares=ejemplares;this.docs=docs;
    }
    private void permiso(Jwt jwt,int proceso){nav.proceso(jwt.getSubject(),tokens.rol(jwt),proceso);}
    public record Inventario(@NotNull(message="Ingresa el número de inventario.")
            @Positive(message="El número de inventario debe ser positivo.")
            @Digits(integer=10,fraction=0,message="El número de inventario debe ser un entero.")
            @DecimalMax(value="2147483647",message="El número de inventario es demasiado grande.") BigDecimal codinv){}
    public record Estado(@NotNull @Min(0) @Max(1) Integer estado){}

    @GetMapping("/{modulo:textos|ejemplares}/opciones")
    public Map<String,Object> opciones(@PathVariable String modulo,@AuthenticationPrincipal Jwt jwt){
        boolean editar=modulo.equals("textos");permiso(jwt,editar?10:11);return textos.opciones(editar);
    }
    @GetMapping("/{modulo:textos|ejemplares}/listado")
    public Map<String,Object> listar(@PathVariable String modulo,@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="") String filtro,@RequestParam(defaultValue="1") String estado,
            @RequestParam(required=false) Long area,@RequestParam(required=false) Long editorial,
            @RequestParam(required=false) Long tipo,@RequestParam(defaultValue="1") int pagina){
        permiso(jwt,modulo.equals("textos")?10:11);return textos.listar(filtro,estado,area,editorial,tipo,pagina);
    }
    @GetMapping("/textos/{id:[0-9]+}")
    public Map<String,Object> detalle(@PathVariable long id,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,10);return textos.detalle(id,"Ficha del texto consultada.");
    }
    @GetMapping("/textos/{id}/documento")
    public ResponseEntity<Resource> descargar(@PathVariable long id,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,10);return docs.descargar(textos.claveDocumento(id));
    }
    @PostMapping(value="/textos",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> crear(@Valid @RequestPart("datos") TextoRequest data,@RequestPart(value="documento",required=false) MultipartFile file,@AuthenticationPrincipal Jwt jwt) throws IOException {
        permiso(jwt,10);return textos.guardar(null,data,file);
    }
    @PutMapping(value="/textos/{id}",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> modificar(@PathVariable long id,@Valid @RequestPart("datos") TextoRequest data,@RequestPart(value="documento",required=false) MultipartFile file,@AuthenticationPrincipal Jwt jwt) throws IOException {
        permiso(jwt,10);return textos.guardar(id,data,file);
    }
    @PatchMapping("/textos/{id}/estado")
    public Map<String,Object> estadoTexto(@PathVariable long id,@Valid @RequestBody Estado data,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,10);return textos.estado(id,data.estado());
    }
    @GetMapping("/ejemplares/{texto:[0-9]+}")
    public Map<String,Object> listarEjemplares(@PathVariable long texto,@RequestParam(defaultValue="1") int estado,@RequestParam(defaultValue="1") int pagina,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,11);return ejemplares.listar(texto,estado,pagina);
    }
    @PostMapping("/ejemplares/{texto}")
    public Map<String,Object> nuevo(@PathVariable long texto,@Valid @RequestBody Inventario data,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,11);return ejemplares.guardar(texto,null,data.codinv().intValueExact(),jwt.getSubject());
    }
    @PutMapping("/ejemplares/{texto}/{inv}")
    public Map<String,Object> renumerar(@PathVariable long texto,@PathVariable int inv,@Valid @RequestBody Inventario data,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,11);return ejemplares.guardar(texto,inv,data.codinv().intValueExact(),jwt.getSubject());
    }
    @PatchMapping("/ejemplares/{texto}/{inv}/estado")
    public Map<String,Object> estadoEjemplar(@PathVariable long texto,@PathVariable int inv,@Valid @RequestBody Estado data,@AuthenticationPrincipal Jwt jwt){
        permiso(jwt,11);return ejemplares.estado(texto,inv,data.estado(),jwt.getSubject());
    }
}
