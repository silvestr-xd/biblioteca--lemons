package bo.edu.biblioteca.service;
import bo.edu.biblioteca.dto.request.*;
import bo.edu.biblioteca.dto.response.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PersonasService {
    private final JdbcTemplate db;
    private final FotografiasService fotos;
    private final PasswordEncoder encoder;
    private static final String SELECT="""
        select p.*,d.ci,u.login,u.estado as estado_usuario,
        array(select t.numero from telefonos t where t.codper=p.codper order by t.numero) as telefonos
        from personas p left join datos d on d.codper=p.codper left join usuarios u on u.codper=p.codper
        """;
    public PersonasService(JdbcTemplate db,FotografiasService fotos,PasswordEncoder encoder) {this.db=db;this.fotos=fotos;this.encoder=encoder;}
    private PersonaResponse map(ResultSet r,int index) throws SQLException {
        return new PersonaResponse(r.getLong("codper"),r.getString("nombre"),r.getString("ap"),r.getString("am"),
                r.getString("genero"),r.getString("tipoper"),r.getInt("estado"),r.getString("ci"),
                Arrays.asList((String[])r.getArray("telefonos").getArray()),r.getString("foto")!=null,r.getString("login"),r.getObject("estado_usuario",Integer.class));
    }
    public Map<String,Object> listar(String filtro,String estado,String tipo,int pagina) {
        if(!Set.of("1","0","todos").contains(estado) || !Set.of("A","P","todos").contains(tipo) || pagina<1 || filtro.length()>142)
            throw bad("Revisa los filtros y la página solicitada.");
        String where=" where position(lower(?) in lower(concat_ws(' ',p.nombre,p.ap,p.am)))>0";
        List<Object> args=new ArrayList<>();args.add(filtro.trim());
        if(!estado.equals("todos")) {where+=" and p.estado=?";args.add(Integer.valueOf(estado));}
        if(!tipo.equals("todos")) {where+=" and p.tipoper=?";args.add(tipo);}
        long total=db.queryForObject("select count(*) from personas p"+where,Long.class,args.toArray());
        int pages=(int)Math.max(1,(total+14)/15),current=Math.min(pagina,pages);
        args.add((current-1)*15);
        var people=db.query(SELECT+where+" order by lower(coalesce(p.ap,'')),lower(coalesce(p.am,'')),lower(p.nombre),p.codper limit 15 offset ?",this::map,args.toArray());
        var response=ApiResponse.mensaje(200,"Personas consultadas correctamente.");
        response.put("personas",people);response.put("total",total);response.put("pagina",current);response.put("totalPaginas",pages);response.put("tamanoPagina",15);
        return response;
    }
    public PersonaResponse obtener(long id) {
        return db.query(SELECT+" where p.codper=?",this::map,id).stream().findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"La persona no existe."));
    }
    private PersonaResponse bloquear(long id) {
        if(db.queryForList("select codper from personas where codper=? for update",Long.class,id).isEmpty())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"La persona no existe.");
        return obtener(id);
    }
    public String foto(long id) {obtener(id);return db.queryForObject("select foto from personas where codper=?",String.class,id);}
    private String nullable(String value) {return value==null || value.isBlank()?null:value.trim();}
    private void datos(long id,PersonaRequest data) {
        if(data.cedula()==null) {
            try {db.update("delete from datos where codper=?",id);}
            catch(org.springframework.dao.DataIntegrityViolationException e) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,"No puedes quitar una cédula que tiene préstamos registrados.");
            }
        }
        else try {
            db.update("insert into datos(ci,codper) values(?,?) on conflict(codper) do update set ci=excluded.ci",Long.valueOf(data.cedula()),id);
        } catch(org.springframework.dao.DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La cédula ya está registrada para otra persona.");
        }
        var phones=data.telefonos().stream().map(String::trim).toList();
        if(new HashSet<>(phones).size()!=phones.size()) throw bad("No repitas un mismo teléfono para esta persona.");
        db.update("delete from telefonos where codper=?",id);
        for(String phone:phones) db.update("insert into telefonos(codper,numero) values(?,?)",id,phone);
    }
    private Map<String,Object> respuesta(long id,String message) {
        var response=ApiResponse.mensaje(200,message);response.put("persona",obtener(id));return response;
    }
    @Transactional(rollbackFor=Exception.class)
    public Map<String,Object> crear(PersonaRequest data,MultipartFile file) throws IOException {
        Long id=db.queryForObject("insert into personas(nombre,ap,am,genero,tipoper) values(?,?,?,?,?) returning codper",Long.class,
                data.nombre().trim(),nullable(data.ap()),nullable(data.am()),data.genero(),data.tipoper());
        datos(id,data);
        if(file!=null) db.update("update personas set foto=? where codper=?",fotos.guardar(file),id);
        return respuesta(id,"Persona registrada correctamente.");
    }
    @Transactional(rollbackFor=Exception.class)
    public Map<String,Object> modificar(long id,PersonaRequest data,MultipartFile file) throws IOException {
        bloquear(id);
        db.update("update personas set nombre=?,ap=?,am=?,genero=?,tipoper=? where codper=?",data.nombre().trim(),nullable(data.ap()),nullable(data.am()),data.genero(),data.tipoper(),id);
        datos(id,data);
        if(file!=null) db.update("update personas set foto=? where codper=?",fotos.guardar(file),id);
        String full=String.join(" ",java.util.stream.Stream.of(data.nombre(),data.ap(),data.am()).filter(Objects::nonNull).map(String::trim).filter(s->!s.isBlank()).toList());
        db.update("update usuarios set nombre=? where codper=?",full,id);
        return respuesta(id,"Datos de la persona modificados correctamente.");
    }
    @Transactional
    public Map<String,Object> estado(long id,int estado,String actor) {
        if(estado!=0 && estado!=1) throw bad("El estado debe ser activo o baja.");
        var person=bloquear(id);
        if(estado==0 && actor.equals(person.login())) throw new ResponseStatusException(HttpStatus.CONFLICT,"No puedes dar de baja tu propia cuenta mientras la estás utilizando.");
        if(person.estado()!=estado) {
            db.update("update personas set estado=? where codper=?",estado,id);
            db.update("update usuarios set token_version=token_version+1 where codper=?",id);
        }
        return respuesta(id,estado==1?"Persona habilitada correctamente.":"Persona dada de baja correctamente.");
    }
    private void validarClave(AccesoRequest data) {
        if(!data.password().equals(data.repetirPassword())) throw bad("Las contraseñas no coinciden.");
        if(data.password().getBytes(StandardCharsets.UTF_8).length>72) throw bad("La contraseña supera el máximo de 72 bytes UTF-8.");
    }
    @Transactional
    public Map<String,Object> asignarAcceso(long id,AccesoRequest data) {
        var person=bloquear(id);validarClave(data);
        if(person.estado()!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"Habilita a la persona antes de asignarle acceso.");
        if(person.login()!=null) throw new ResponseStatusException(HttpStatus.CONFLICT,"La persona ya tiene una cuenta de acceso.");
        var roles=db.queryForList("select codr from roles where por_defecto and estado=1 for share",Long.class);
        if(roles.isEmpty()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Habilita el rol inicial de las cuentas (originalmente LECTOR) antes de asignar acceso.");
        String full=String.join(" ",java.util.stream.Stream.of(person.nombre(),person.ap(),person.am()).filter(Objects::nonNull).filter(s->!s.isBlank()).toList());
        try {
            db.update("insert into usuarios(login,passwd,nombre,estado,codper) values(?,?,?,1,?)",data.login(),encoder.encode(data.password()),full,id);
        } catch(org.springframework.dao.DuplicateKeyException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"El nombre de usuario ya está registrado.");
        }
        db.update("insert into rolusu(login,codr) values(?,?)",data.login(),roles.getFirst());
        return respuesta(id,"Datos de acceso asignados correctamente.");
    }
    @Transactional
    public Map<String,Object> modificarAcceso(long id,AccesoRequest data) {
        var person=bloquear(id);validarClave(data);
        if(person.login()==null) throw new ResponseStatusException(HttpStatus.CONFLICT,"La persona todavía no tiene datos de acceso.");
        if(!person.login().equals(data.login())) throw new ResponseStatusException(HttpStatus.CONFLICT,"El nombre de usuario es la clave primaria y no se puede modificar.");
        if(person.estado()!=1) throw new ResponseStatusException(HttpStatus.CONFLICT,"Habilita a la persona antes de modificar su contraseña.");
        db.update("update usuarios set passwd=?,token_version=token_version+1 where codper=?",encoder.encode(data.password()),id);
        return respuesta(id,"Contraseña modificada correctamente. Las sesiones anteriores de esa cuenta se cerraron.");
    }
    private ResponseStatusException bad(String message) {return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}
