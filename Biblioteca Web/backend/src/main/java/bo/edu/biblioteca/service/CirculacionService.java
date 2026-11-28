package bo.edu.biblioteca.service;

import bo.edu.biblioteca.dto.response.ApiResponse;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CirculacionService {
    private final JdbcTemplate db;
    public CirculacionService(JdbcTemplate db){this.db=db;}
    public enum Vista {
        PRESTAMOS(12), DEVOLUCIONES(13), ANULACIONES(14);
        public final int proceso;
        Vista(int proceso){this.proceso=proceso;}
    }
    private static final String PERSONA=" join datos dt on dt.ci=p.ci join personas a on a.codper=dt.codper ";
    private static final String NOMBRE="concat_ws(' ',a.nombre,a.ap,a.am)";
    private static final String PRESTAMO="p.codp,p.fecha::text as fecha,p.fini::text as fini,p.ffin::text as ffin,p.tipopres,p.estado,p.ci::text as ci,p.login,"+NOMBRE+" as estudiante ";
    private static final String PROPIOS=" from mprestamo p" + PERSONA +
            " join usuarios u on u.codper=a.codper where u.login=?";
    private static final String DEVOLUCION="v.codd,p.codp,v.fecha::text as fecha,p.fini::text as fini,p.ffin::text as ffin,p.tipopres,v.estado,p.estado as prestamoestado,p.ci::text as ci,v.login,"+NOMBRE+" as estudiante ";
    private static ResponseStatusException conflicto(String s){return new ResponseStatusException(HttpStatus.CONFLICT,s);}
    private static ResponseStatusException noExiste(String s){return new ResponseStatusException(HttpStatus.NOT_FOUND,s);}
    private static ResponseStatusException invalido(String s){return new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}

    @Transactional(readOnly=true)
    public Map<String,Object> opciones(){
        var r=ApiResponse.mensaje(200,"Opciones del préstamo consultadas.");
        r.put("estudiantes",db.queryForList("select d.ci::text as ci,concat_ws(' ',p.nombre,p.ap,p.am) as nombre from personas p join datos d on d.codper=p.codper where p.tipoper='P' and p.estado=1 order by lower(p.nombre),p.codper"));
        r.put("ejemplares",db.queryForList("select e.codinv,t.titulo from ejemplares e join textos t on t.codt=e.codt where e.estado=1 and e.disponible=1 and t.estado=1 order by lower(t.titulo),e.codinv"));
        return r;
    }

    @Transactional(readOnly=true)
    public Map<String,Object> listar(Vista vista,LocalDate desde,LocalDate hasta,String estudiante,String estado,Long prestamo,Integer inventario,int pagina){
        if(desde!=null && hasta!=null && hasta.isBefore(desde))throw invalido("La fecha final del filtro no puede ser anterior a la inicial.");
        if(estudiante.length()>150 || pagina<1 || (prestamo!=null && prestamo<1) || (inventario!=null && inventario<1))throw invalido("Revisa los filtros de búsqueda.");
        boolean anula=vista==Vista.ANULACIONES;
        String from=(anula?" from mdevol v join mprestamo p on p.codp=v.codp ":" from mprestamo p ")+PERSONA;
        String cab=anula?"v":"p";StringBuilder where=new StringBuilder(" where true");List<Object> args=new ArrayList<>();
        if(desde!=null){where.append(" and "+cab+".fecha>=?");args.add(desde);}
        if(hasta!=null){where.append(" and "+cab+".fecha<=?");args.add(hasta);}
        if(!estudiante.isBlank()){
            where.append(" and (position(lower(?) in lower("+NOMBRE+"))>0 or position(lower(?) in lower(concat_ws(' ',a.ap,a.am,a.nombre)))>0)");
            args.add(estudiante.strip());args.add(estudiante.strip());
        }
        if(vista==Vista.DEVOLUCIONES){
            if(!Set.of("prestados","devueltos").contains(estado))throw invalido("Selecciona Prestados o Devueltos.");
            where.append(" and p.estado=1 and exists(select 1 from dprestamo d where d.codp=p.codp and d.estado=?");
            args.add(estado.equals("prestados")?1:0);
            if(inventario!=null){where.append(" and d.codinv=?");args.add(inventario);}
            where.append(")");
            if(prestamo!=null){where.append(" and p.codp=?");args.add(prestamo);}
        }else{
            if(!Set.of("1","0","todos").contains(estado))throw invalido("Selecciona Activos, Bajas o Todos.");
            if(!estado.equals("todos")){where.append(" and "+cab+".estado=?");args.add(Integer.parseInt(estado));}
        }
        long total=db.queryForObject("select count(*)"+from+where,Long.class,args.toArray());
        var r=TextosService.pagina(total,pagina,15);
        args.add(((int)r.get("pagina")-1)*15L);
        r.put("registros",db.queryForList("select "+(anula?DEVOLUCION:PRESTAMO)+from+where+" order by "+cab+".fecha desc,"+(anula?"v.codd":"p.codp")+" desc limit 15 offset ?",args.toArray()));
        return r;
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Map<String,Object> detalle(Vista vista,long id){
        boolean anula=vista==Vista.ANULACIONES;
        String sql=anula?"select "+DEVOLUCION+"from mdevol v join mprestamo p on p.codp=v.codp"+PERSONA+"where v.codd=?":
                "select "+PRESTAMO+"from mprestamo p"+PERSONA+"where p.codp=?";
        var fila=db.queryForList(sql,id).stream().findFirst().orElseThrow(()->noExiste("La operación no existe."));
        var r=ApiResponse.mensaje(200,anula?"Devolución consultada.":"Préstamo consultado.");
        r.put("registro",fila);
        String items=anula?"""
            select d.codinv,t.titulo,case when v.estado=1 then 'Devuelto' else 'Devolución anulada' end as situacion
            from ddevol d join mdevol v on v.codd=d.codd join ejemplares e on e.codinv=d.codinv join textos t on t.codt=e.codt
            where d.codd=? order by d.codinv
            """:"""
            select d.codinv,t.titulo,case when d.estado=1 then 'Prestado'
                when exists(select 1 from mdevol v join ddevol dv on dv.codd=v.codd where v.codp=d.codp and dv.codinv=d.codinv and v.estado=1) then 'Devuelto'
                else 'Préstamo anulado' end as situacion
            from dprestamo d join ejemplares e on e.codinv=d.codinv join textos t on t.codt=e.codt where d.codp=? order by d.codinv
            """;
        r.put("ejemplares",db.queryForList(items,id));return r;
    }
    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Map<String,Object> misPrestamos(String login,int pagina) {
        long total=db.queryForObject("select count(*)"+PROPIOS,Long.class,login);
        var respuesta=TextosService.pagina(total,pagina,15);
        respuesta.put("mensaje","Tus préstamos se consultaron correctamente.");
        respuesta.put("registros",db.queryForList("select "+PRESTAMO+"""
                ,(select count(*) from dprestamo d where d.codp=p.codp) as cantidad,
                 (select count(*) from dprestamo d where d.codp=p.codp and d.estado=1) as pendientes
                """+PROPIOS+" order by p.fecha desc,p.codp desc limit 15 offset ?",
                login,((int)respuesta.get("pagina")-1)*15L));
        return respuesta;
    }

    @Transactional(readOnly=true,isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Map<String,Object> miPrestamo(String login,long id) {
        if(id<1)throw invalido("El identificador del préstamo debe ser positivo.");
        if(db.queryForList("select p.codp"+PROPIOS+" and p.codp=?",Long.class,login,id).isEmpty())
            throw noExiste("El préstamo no está disponible en tu cuenta.");
        return detalle(Vista.PRESTAMOS,id);
    }

    private List<Integer> inventarios(List<Integer> ids){
        if(ids==null || ids.isEmpty() || ids.stream().anyMatch(i->i==null || i<=0))throw invalido("Selecciona al menos un ejemplar válido.");
        var ordenados=new TreeSet<>(ids);
        if(ordenados.size()!=ids.size())throw invalido("No repitas un ejemplar en la misma operación.");
        return List.copyOf(ordenados);
    }
    private Map<String,Object> activo(long codp){
        var p=db.queryForList("select estado,fini::text as fini from mprestamo where codp=? for update",codp).stream().findFirst()
                .orElseThrow(()->noExiste("El préstamo no existe."));
        if((int)p.get("estado")!=1)throw conflicto("El préstamo está dado de baja.");
        return p;
    }
    private static Map<String,Object> resultado(String mensaje,String campo,long codigo){
        var r=ApiResponse.mensaje(200,mensaje);r.put(campo,codigo);return r;
    }
    @Transactional
    public Map<String,Object> prestar(LocalDate fecha,LocalDate fini,LocalDate ffin,int tipo,long ci,List<Integer> ids,String login){
        if(ffin.isBefore(fini))throw invalido("La fecha fin no puede ser anterior a la fecha de inicio.");
        var copias=inventarios(ids);
        if(db.queryForList("select 1 from datos d join personas p on p.codper=d.codper where d.ci=? and p.estado=1 and p.tipoper='P' for share of d,p",Integer.class,ci).isEmpty())
            throw invalido("Selecciona un estudiante activo con cédula registrada.");
        long codp=db.queryForObject("insert into mprestamo(fecha,fini,ffin,tipopres,ci,login) values(?,?,?,?,?,?) returning codp",Long.class,fecha,fini,ffin,tipo,ci,login);
        for(int inv:copias){
            if(db.queryForList("select 1 from ejemplares e join textos t on t.codt=e.codt where e.codinv=? and e.disponible=1 and e.estado=1 and t.estado=1 for update of e for share of t",Integer.class,inv).isEmpty())
                throw conflicto("El ejemplar "+inv+" ya no está libre o está de baja.");
            db.update("update ejemplares set disponible=0 where codinv=?",inv);
            db.update("insert into dprestamo(codp,codinv) values(?,?)",codp,inv);
        }
        return resultado("Préstamo registrado correctamente.","codp",codp);
    }
    @Transactional
    public Map<String,Object> anularPrestamo(long codp){
        activo(codp);
        var ids=db.queryForList("select codinv from dprestamo where codp=? and estado=1 order by codinv",Integer.class,codp);
        for(int inv:ids){
            if(db.update("update ejemplares set disponible=1 where codinv=? and disponible=0",inv)!=1 ||
                    db.update("update dprestamo set estado=0 where codp=? and codinv=? and estado=1",codp,inv)!=1)
                throw conflicto("Cambió el inventario del préstamo. Vuelve a consultar el detalle.");
        }
        db.update("update mprestamo set estado=0 where codp=?",codp);
        return resultado("Préstamo dado de baja. Sus ejemplares pendientes vuelven a estar libres.","codp",codp);
    }
    @Transactional
    public Map<String,Object> devolver(long codp,List<Integer> ids,String login){
        var copias=inventarios(ids);var p=activo(codp);
        LocalDate fecha=LocalDate.parse(ApiResponse.fecha());
        if(fecha.isBefore(LocalDate.parse((String)p.get("fini"))))throw invalido("El préstamo todavía no ha comenzado.");
        long codd=db.queryForObject("insert into mdevol(fecha,login,codp) values(?,?,?) returning codd",Long.class,fecha,login,codp);
        for(int inv:copias){
            if(db.queryForList("select 1 from ejemplares where codinv=? and disponible=0 for update",Integer.class,inv).isEmpty())
                throw conflicto("El ejemplar "+inv+" ya no está pendiente de devolución.");
            if(db.update("update dprestamo set estado=0 where codp=? and codinv=? and estado=1",codp,inv)!=1)
                throw conflicto("El ejemplar "+inv+" no está pendiente en este préstamo.");
            db.update("update ejemplares set disponible=1 where codinv=?",inv);
            db.update("insert into ddevol(codd,codinv) values(?,?)",codd,inv);
        }
        return resultado("Devolución registrada correctamente.","codd",codd);
    }
    @Transactional
    public Map<String,Object> anularDevolucion(long codd){
        long codp=db.queryForList("select codp from mdevol where codd=?",Long.class,codd).stream().findFirst().orElseThrow(()->noExiste("La devolución no existe."));
        activo(codp);
        if(db.update("update mdevol set estado=0 where codd=? and estado=1",codd)!=1)throw conflicto("Esta devolución ya fue anulada.");
        var copias=db.queryForList("select codinv from ddevol where codd=? order by codinv",Integer.class,codd);
        for(int inv:copias){
            if(db.update("update ejemplares set disponible=0 where codinv=? and disponible=1 and estado=1",inv)!=1)
                throw conflicto("No se puede anular: el ejemplar "+inv+" está ocupado o dado de baja.");
            if(db.update("update dprestamo set estado=1 where codp=? and codinv=? and estado=0",codp,inv)!=1)
                throw conflicto("No se pudo restablecer el préstamo del ejemplar "+inv+".");
        }
        return resultado("Devolución anulada. Sus ejemplares quedan pendientes de devolución.","codd",codd);
    }
}
