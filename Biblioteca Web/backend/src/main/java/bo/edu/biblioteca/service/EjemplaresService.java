package bo.edu.biblioteca.service;

import bo.edu.biblioteca.dto.response.ApiResponse;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EjemplaresService {
    private final JdbcTemplate db;
    public EjemplaresService(JdbcTemplate db){this.db=db;}
    private void exigirTexto(long texto){
        if(db.queryForList("select 1 from textos where codt=?",Integer.class,texto).isEmpty())throw TextosService.falta("El texto seleccionado no existe.");
    }
    public Map<String,Object> listar(long texto,int estado,int pagina){
        exigirTexto(texto);
        if(estado!=0 && estado!=1)throw TextosService.bad("Elige Activos o Bajas.");
        var total=db.queryForObject("select count(*) from ejemplares where codt=? and estado=?",Long.class,texto,estado);
        var r=TextosService.pagina(total,pagina,10);
        r.put("registros",db.queryForList("select codinv,disponible,estado,codt from ejemplares where codt=? and estado=? order by codinv limit 10 offset ?",texto,estado,((int)r.get("pagina")-1)*10L));return r;
    }
    private long responsable(String login){
        var id=db.queryForObject("select codper from usuarios where login=?",Long.class,login);
        if(id==null)throw TextosService.bad("Tu cuenta no está vinculada a una persona.");return id;
    }
    private Map<String,Object> resultado(long texto,int inv,String mensaje){
        var r=ApiResponse.mensaje(200,mensaje);r.put("registro",db.queryForMap("select codinv,codt,disponible,estado from ejemplares where codt=? and codinv=?",texto,inv));return r;
    }
    @Transactional
    public Map<String,Object> guardar(long texto,Integer anterior,int nuevo,String login){
        exigirTexto(texto);
        try {
            if(anterior==null)db.update("insert into ejemplares(codinv,codt,per_resp) values(?,?,?)",nuevo,texto,responsable(login));
            else if(db.update("update ejemplares set codinv=? where codt=? and codinv=?",nuevo,texto,anterior)==0)
                throw TextosService.falta("El ejemplar no pertenece al texto seleccionado.");
        } catch(DuplicateKeyException e){
            throw new ResponseStatusException(HttpStatus.CONFLICT,"El número de inventario ya está registrado.");
        }
        return resultado(texto,nuevo,anterior==null?"Ejemplar registrado correctamente.":"Número de inventario modificado.");
    }
    @Transactional
    public Map<String,Object> estado(long texto,int inv,int estado,String login){
        var disponibles=db.queryForList("select disponible from ejemplares where codt=? and codinv=? for update",Integer.class,texto,inv);
        if(disponibles.isEmpty())throw TextosService.falta("El ejemplar no pertenece al texto seleccionado.");
        if(estado==0 && disponibles.getFirst()==0)throw new ResponseStatusException(HttpStatus.CONFLICT,"No puedes dar de baja un ejemplar pendiente de devolución.");
        db.update("update ejemplares set estado=?,per_anula=? where codt=? and codinv=?",estado,estado==0?responsable(login):null,texto,inv);
        return resultado(texto,inv,estado==1?"Ejemplar habilitado.":"Ejemplar dado de baja.");
    }
}
