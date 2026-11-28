package bo.edu.biblioteca.controller;
import bo.edu.biblioteca.dto.request.*;
import bo.edu.biblioteca.dto.response.ApiResponse;
import bo.edu.biblioteca.service.*;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/personas")
public class PersonasController {
    private final PersonasService personas;
    private final NavegacionService nav;
    private final JwtTokens tokens;
    private final FotografiasService fotos;
    public PersonasController(PersonasService personas,NavegacionService nav,JwtTokens tokens,FotografiasService fotos) {
        this.personas=personas;this.nav=nav;this.tokens=tokens;this.fotos=fotos;
    }
    private void permiso(Jwt jwt) {nav.proceso(jwt.getSubject(),tokens.rol(jwt),4);}
    @GetMapping public Map<String,Object> listar(@AuthenticationPrincipal Jwt jwt,
            @RequestParam(defaultValue="") String filtro,@RequestParam(defaultValue="1") String estado,
            @RequestParam(defaultValue="todos") String tipo,@RequestParam(defaultValue="1") int pagina) {
        permiso(jwt);return personas.listar(filtro,estado,tipo,pagina);
    }
    @GetMapping("/{id}") public Map<String,Object> obtener(@PathVariable long id,@AuthenticationPrincipal Jwt jwt) {
        permiso(jwt);var response=ApiResponse.mensaje(200,"Datos de la persona consultados correctamente.");response.put("persona",personas.obtener(id));return response;
    }
    @GetMapping("/{id}/foto") public ResponseEntity<byte[]> foto(@PathVariable long id,@AuthenticationPrincipal Jwt jwt) throws IOException {
        permiso(jwt);return fotos.obtener(personas.foto(id));
    }
    @PostMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> crear(@Valid @RequestPart("datos") PersonaRequest data,
            @RequestPart(value="foto",required=false) MultipartFile file,@AuthenticationPrincipal Jwt jwt) throws IOException {
        permiso(jwt);return personas.crear(data,file);
    }
    @PutMapping(value="/{id}",consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> modificar(@PathVariable long id,@Valid @RequestPart("datos") PersonaRequest data,
            @RequestPart(value="foto",required=false) MultipartFile file,@AuthenticationPrincipal Jwt jwt) throws IOException {
        permiso(jwt);return personas.modificar(id,data,file);
    }
    public record EstadoRequest(
            @jakarta.validation.constraints.NotNull(message="Indica el estado de la persona.")
            @jakarta.validation.constraints.Min(value=0,message="El estado debe ser 0 (baja) o 1 (activo).")
            @jakarta.validation.constraints.Max(value=1,message="El estado debe ser 0 (baja) o 1 (activo).") Integer estado) {}
    @PatchMapping("/{id}/estado") public Map<String,Object> estado(@PathVariable long id,@Valid @RequestBody EstadoRequest data,@AuthenticationPrincipal Jwt jwt) {
        permiso(jwt);return personas.estado(id,data.estado(),jwt.getSubject());
    }
    @PostMapping("/{id}/acceso") public Map<String,Object> asignar(@PathVariable long id,@Valid @RequestBody AccesoRequest data,@AuthenticationPrincipal Jwt jwt) {
        permiso(jwt);return personas.asignarAcceso(id,data);
    }
    @PutMapping("/{id}/acceso") public Map<String,Object> clave(@PathVariable long id,@Valid @RequestBody AccesoRequest data,@AuthenticationPrincipal Jwt jwt) {
        permiso(jwt);return personas.modificarAcceso(id,data);
    }
}
