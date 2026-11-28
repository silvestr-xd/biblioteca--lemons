package bo.edu.biblioteca.service;

import bo.edu.biblioteca.dto.response.UsuarioResponse.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NavegacionService {
    private final JdbcTemplate db;
    public NavegacionService(JdbcTemplate db) {this.db=db;}
    public List<Rol> roles(String login) {
        return db.query("select r.codr,r.nombre from roles r join rolusu ru on ru.codr=r.codr where ru.login=? and r.estado=1 order by r.nombre",
                (r,i)->new Rol(r.getLong("codr"),r.getString("nombre")),login);
    }
    public boolean asignado(String login,Long role) {return role!=null && roles(login).stream().anyMatch(r->r.codr()==role);}
    public void exigirRol(String login,Long role) {
        if(!asignado(login,role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"El rol no está activo o no está asignado a tu cuenta.");
    }
    public List<Menu> menus(String login,Long role) {
        if(!asignado(login,role)) return List.of();
        return db.query("select m.codm,m.nombre from menus m join rolme rm on rm.codm=m.codm where rm.codr=? and m.estado=1 order by m.codm",
                (r,i)->new Menu(r.getLong("codm"),r.getString("nombre"),procesos(r.getLong("codm"))),role);
    }
    private List<Proceso> procesos(long menu) {
        return db.query("select p.codp,p.nombre,p.enlace from procesos p join mepro mp on mp.codp=p.codp where mp.codm=? and p.estado=1 order by p.codp",
                (r,i)->new Proceso(r.getLong("codp"),r.getString("nombre"),r.getString("enlace")),menu);
    }
    public Proceso proceso(String login,Long role,long id) {
        exigirRol(login,role);
        return menus(login,role).stream().flatMap(m->m.procesos().stream()).filter(p->p.codp()==id).findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN,"El proceso no está disponible para tu rol activo."));
    }
}
