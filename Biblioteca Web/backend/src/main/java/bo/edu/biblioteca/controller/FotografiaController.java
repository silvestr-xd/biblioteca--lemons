package bo.edu.biblioteca.controller;
import bo.edu.biblioteca.dto.response.ApiResponse;
import bo.edu.biblioteca.service.FotografiasService;
import java.io.IOException;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth/foto")
public class FotografiaController {
    private final JdbcTemplate db;
    private final FotografiasService fotos;
    public FotografiaController(JdbcTemplate db,FotografiasService fotos) {this.db=db;this.fotos=fotos;}
    @GetMapping public ResponseEntity<byte[]> get(@AuthenticationPrincipal Jwt jwt) throws IOException {
        return fotos.obtener(db.queryForObject("select p.foto from personas p join usuarios u on u.codper=p.codper where u.login=?",String.class,jwt.getSubject()));
    }
    @Transactional(rollbackFor=Exception.class)
    @PutMapping(consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String,Object> put(@RequestParam("foto") MultipartFile file,@AuthenticationPrincipal Jwt jwt) throws IOException {
        String name=fotos.guardar(file);
        int updated=db.update("update personas set foto=? where codper=(select codper from usuarios where login=?)",name,jwt.getSubject());
        if(updated!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"No se encontró la persona asociada a tu cuenta.");
        return ApiResponse.mensaje(200,"Fotografía modificada correctamente.");
    }
}
