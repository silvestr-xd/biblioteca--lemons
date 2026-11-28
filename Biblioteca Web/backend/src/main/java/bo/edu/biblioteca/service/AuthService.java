package bo.edu.biblioteca.service;
import bo.edu.biblioteca.dto.request.LoginRequest;
import bo.edu.biblioteca.dto.response.*;
import bo.edu.biblioteca.security.jwt.JwtTokens;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final AuthenticationManager authentication;
    private final JwtTokens tokens;
    private final NavegacionService nav;
    private final JdbcTemplate db;
    public AuthService(AuthenticationManager authentication,JwtTokens tokens,NavegacionService nav,JdbcTemplate db) {
        this.authentication=authentication;this.tokens=tokens;this.nav=nav;this.db=db;
    }
    public UsuarioResponse login(LoginRequest input) {
        try {
            var user=authentication.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(input.login().trim(),input.password()));
            var roles=nav.roles(user.getName());Long role=roles.isEmpty()?null:roles.getFirst().codr();
            return perfil(user.getName(),role,tokens.emitir(user.getName(),role).access_token(),"Inicio de sesión correcto.");
        } catch(AuthenticationException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Usuario o contraseña incorrectos.");
        }
    }
    public UsuarioResponse actual(Jwt jwt) {return perfil(jwt.getSubject(),tokens.rol(jwt),null,"Datos del usuario consultados correctamente.");}
    private UsuarioResponse perfil(String login,Long role,String token,String message) {
        var p=db.queryForMap("select p.nombre,p.ap,p.am,p.foto,d.ci from usuarios u join personas p on p.codper=u.codper left join datos d on d.codper=p.codper where u.login=?",login);
        String name=java.util.stream.Stream.of(p.get("nombre"),p.get("ap"),p.get("am")).filter(java.util.Objects::nonNull).map(Object::toString).filter(s->!s.isBlank()).collect(java.util.stream.Collectors.joining(" "));
        Long selected=nav.asignado(login,role)?role:null;
        return new UsuarioResponse(ApiResponse.fecha(),"correcto",message,p.get("ci") instanceof Number n?n.longValue():null,name,login,
                token,"Bearer",tokens.duracion(),nav.roles(login),selected,nav.menus(login,selected),p.get("foto")!=null);
    }
    @Transactional
    public UsuarioResponse cambiarRol(Jwt jwt,long role) {
        nav.exigirRol(jwt.getSubject(),role);
        var result=perfil(jwt.getSubject(),role,tokens.emitir(jwt.getSubject(),role).access_token(),"Rol activo actualizado correctamente.");
        tokens.revocar(jwt);return result;
    }
}
