package bo.edu.biblioteca.service;

import bo.edu.biblioteca.dto.request.CatalogoRequest;
import bo.edu.biblioteca.dto.response.ApiResponse;
import bo.edu.biblioteca.service.CatalogoService.Tipo;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class GestionSeguridadService {
    private final JdbcTemplate db;
    private final CatalogoService catalogo;
    private final NavegacionService nav;
    public GestionSeguridadService(JdbcTemplate db,CatalogoService catalogo,NavegacionService nav) {
        this.db=db;this.catalogo=catalogo;this.nav=nav;
    }
    public enum Relacion {
        MENU_PROCESOS(17,"menus","codm","procesos","codp","mepro"),
        ROL_MENUS(18,"roles","codr","menus","codm","rolme"),
        USUARIO_ROLES(19,"usuarios","login","roles","codr","rolusu");
        public final int proceso;
        final String origen,claveOrigen,destino,claveDestino,union;
        Relacion(int proceso,String origen,String claveOrigen,String destino,String claveDestino,String union){
            this.proceso=proceso;this.origen=origen;this.claveOrigen=claveOrigen;this.destino=destino;this.claveDestino=claveDestino;this.union=union;
        }
    }
    // Serializar únicamente las escrituras administrativas antes de verificar los permisos.
    private void iniciarCambio(String login,Long rol,int proceso){
        db.execute("select pg_advisory_xact_lock(19208,1519)");
        nav.proceso(login,rol,proceso);
    }
    private Set<Integer> procesosAdministrables() {
        return new HashSet<>(db.queryForList("""
            select distinct mp.codp from mepro mp join procesos p on p.codp=mp.codp
            join menus m on m.codm=mp.codm join rolme rm on rm.codm=m.codm
            join roles r on r.codr=rm.codr join rolusu ru on ru.codr=r.codr
            join usuarios u on u.login=ru.login join personas pe on pe.codper=u.codper
            where mp.codp between 15 and 19 and p.estado=1 and m.estado=1 and r.estado=1 and u.estado=1 and pe.estado=1
            """,Integer.class));
    }
    private void conservarAcceso(Set<Integer> antes){
        if(!procesosAdministrables().containsAll(antes))throw new ResponseStatusException(HttpStatus.CONFLICT,
                "El cambio dejaría una función de Seguridad sin ninguna cuenta con acceso. Asigna primero un acceso alternativo.");
    }
    @Transactional
    public Map<String,Object> guardar(String login,Long rol,Tipo tipo,Long id,CatalogoRequest data){
        iniciarCambio(login,rol,tipo.proceso());
        return catalogo.guardar(tipo,id,data);
    }
    @Transactional
    public Map<String,Object> estado(String login,Long rol,Tipo tipo,long id,int estado){
        iniciarCambio(login,rol,tipo.proceso());
        var antes=estado==0?procesosAdministrables():null;
        var resultado=catalogo.estado(tipo,id,estado);
        if(antes!=null)conservarAcceso(antes);
        return resultado;
    }

    private static void filtros(String filtro,int pagina,int max){
        if(filtro.length()>max || pagina<1)throw TextosService.bad("Revisa el filtro y la página solicitada.");
    }
    private Map<String,Object> pagina(String select,String from,List<Object> valores,int numero){
        long total=db.queryForObject("select count(*) "+from,Long.class,valores.toArray());
        var r=TextosService.pagina(total,numero,10);var args=new ArrayList<>(valores);
        args.add(((int)r.get("pagina")-1)*10L);
        r.put("registros",db.queryForList(select+" "+from+" order by lower(s.nombre),s.id limit 10 offset ?",args.toArray()));return r;
    }
    private static final String CUENTAS="""
        select u.codper as id,u.login,concat_ws(' ',pe.nombre,pe.ap,pe.am) as nombre,
               concat_ws(' ',pe.ap,pe.am,pe.nombre) as apellidos
        from usuarios u join personas pe on pe.codper=u.codper where u.estado=1 and pe.estado=1
        """;
    public Map<String,Object> origenes(Relacion r,String filtro,int numero){
        boolean usuarios=r==Relacion.USUARIO_ROLES;
        filtros(filtro,numero,usuarios?150:40);
        String fuente=usuarios?CUENTAS:"select "+r.claveOrigen+" as id,nombre from "+r.origen+" where estado=1";
        String from="from ("+fuente+") s where (position(lower(?) in lower(s.nombre))>0";
        String f=filtro.strip();List<Object> args=new ArrayList<>(List.of(f));
        if(usuarios){from+=" or position(lower(?) in lower(s.login))>0 or position(lower(?) in lower(s.apellidos))>0";args.add(f);args.add(f);}
        return pagina("select s.id,s.nombre"+(usuarios?",s.login":""),from+")",args,numero);
    }
    private Object claveActiva(Relacion r,long id,boolean bloquear){
        String sql=r==Relacion.USUARIO_ROLES?
                "select u.login from usuarios u join personas p on p.codper=u.codper where u.codper=? and u.estado=1 and p.estado=1":
                "select "+r.claveOrigen+" from "+r.origen+" where "+r.claveOrigen+"=? and estado=1";
        var filas=db.query(sql+(bloquear?" for share":""),(rs,n)->rs.getObject(1),id);
        if(filas.isEmpty())throw TextosService.falta("El registro seleccionado no existe o está de baja.");
        return filas.getFirst();
    }
    public Map<String,Object> destinos(Relacion r,long id,String filtro,String estado,int numero){
        filtros(filtro,numero,40);
        if(!Set.of("todos","si","no").contains(estado))throw TextosService.bad("Selecciona Todos, Sí asignados o No asignados.");
        Object clave=claveActiva(r,id,false);
        String from="from (select "+r.claveDestino+" as id,nombre from "+r.destino+" where estado=1) s left join "+r.union+
                " v on v."+r.claveDestino+"=s.id and v."+r.claveOrigen+"=? where position(lower(?) in lower(s.nombre))>0";
        if(!estado.equals("todos"))from+=" and v."+r.claveDestino+(estado.equals("si")?" is not null":" is null");
        return pagina("select s.id,s.nombre,(v."+r.claveDestino+" is not null) as asignado",from,List.of(clave,filtro.strip()),numero);
    }
    @Transactional
    public Map<String,Object> asignar(String login,Long rol,Relacion r,long id,long destino,boolean asignado){
        iniciarCambio(login,rol,r.proceso);
        Object clave=claveActiva(r,id,true);
        if(db.queryForList("select 1 from "+r.destino+" where "+r.claveDestino+"=? and estado=1 for share",Integer.class,destino).isEmpty())
            throw TextosService.falta("El elemento que intentas asignar no existe o está de baja.");
        if(asignado) db.update("insert into "+r.union+"("+r.claveOrigen+","+r.claveDestino+") values(?,?) on conflict do nothing",clave,destino);
        else {
            var antes=procesosAdministrables();
            int cambios=db.update("delete from "+r.union+" where "+r.claveOrigen+"=? and "+r.claveDestino+"=?",clave,destino);
            if(cambios>0)conservarAcceso(antes);
        }
        var resp=ApiResponse.mensaje(200,asignado?"Asignación guardada.":"Asignación retirada.");
        resp.put("asignado",asignado);return resp;
    }
}
