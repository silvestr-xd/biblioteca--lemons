package bo.edu.biblioteca.service;

import bo.edu.biblioteca.dto.request.AutorRequest;
import bo.edu.biblioteca.dto.request.CatalogoRequest;
import bo.edu.biblioteca.dto.response.ApiResponse;
import bo.edu.biblioteca.dto.response.CatalogoResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogoService {
    public enum Tipo {
        AREAS("areas","coda",6,10),
        EDITORIALES("editoriales","code",7,10),
        TIPOS("tipos","codtipo",8,10),
        AUTORES("autores","coda",9,15),
        ROLES("roles","codr",15,15),
        MENUS("menus","codm",16,10);
        final String tabla,clave;
        final int proceso,tamano;
        Tipo(String tabla,String clave,int proceso,int tamano) {
            this.tabla=tabla;this.clave=clave;this.proceso=proceso;this.tamano=tamano;
        }
        public int proceso() {return proceso;}
    }
    private final JdbcTemplate db;
    public CatalogoService(JdbcTemplate db) {this.db=db;}
    public Tipo tipo(String nombre) {
        return Arrays.stream(Tipo.values()).filter(t->t.proceso<=9 && t.tabla.equals(nombre)).findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"El catálogo no existe."));
    }
    // Los nombres SQL proceden exclusivamente de Tipo; los datos usan parámetros.
    private String select(Tipo tipo) {
        return "select "+tipo.clave+" as id,nombre,estado,"+
                (tipo==Tipo.AUTORES?"ap,am,genero":"null::text as ap,null::text as am,null::text as genero")+","+
                (tipo==Tipo.TIPOS?"sw":"null::integer as sw")+" from "+tipo.tabla;
    }
    private CatalogoResponse map(ResultSet r,int index) throws SQLException {
        return new CatalogoResponse(r.getLong("id"),r.getString("nombre"),r.getString("ap"),r.getString("am"),
                r.getString("genero"),r.getInt("estado"),r.getObject("sw",Integer.class));
    }
    public Map<String,Object> listar(Tipo tipo,String filtro,String estado,int pagina) {
        if(!Set.of("1","0","todos").contains(estado) || pagina<1 || filtro.length()>(tipo==Tipo.AUTORES?142:40))
            throw bad("Revisa los filtros y la página solicitada.");
        String nombre=tipo==Tipo.AUTORES?"concat_ws(' ',nombre,ap,am)":"nombre";
        String where=" where position(lower(?) in lower("+nombre+"))>0";
        List<Object> args=new ArrayList<>();args.add(filtro.trim());
        if(!estado.equals("todos")) {where+=" and estado=?";args.add(Integer.valueOf(estado));}
        long total=db.queryForObject("select count(*) from "+tipo.tabla+where,Long.class,args.toArray());
        int pages=(int)Math.max(1,(total+tipo.tamano-1)/tipo.tamano),current=Math.min(pagina,pages);
        args.add((long)(current-1)*tipo.tamano);
        String orden=tipo==Tipo.AUTORES?"lower(coalesce(ap,'')),lower(coalesce(am,'')),lower(nombre)":"lower(nombre)";
        var registros=db.query(select(tipo)+where+" order by "+orden+","+tipo.clave+" limit "+tipo.tamano+" offset ?",this::map,args.toArray());
        var response=ApiResponse.mensaje(200,"Consulta realizada correctamente.");
        response.put("registros",registros);response.put("total",total);response.put("pagina",current);
        response.put("totalPaginas",pages);response.put("tamanoPagina",tipo.tamano);
        return response;
    }
    private CatalogoResponse obtener(Tipo tipo,long id) {
        return db.query(select(tipo)+" where "+tipo.clave+"=?",this::map,id).stream().findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"El registro no existe."));
    }
    private void bloquear(Tipo tipo,long id) {
        if(db.queryForList("select "+tipo.clave+" from "+tipo.tabla+" where "+tipo.clave+"=? for update",Long.class,id).isEmpty())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"El registro no existe.");
    }
    public Map<String,Object> respuesta(Tipo tipo,long id,String mensaje) {
        var response=ApiResponse.mensaje(200,mensaje);response.put("registro",obtener(tipo,id));return response;
    }
    @Transactional
    public Map<String,Object> guardar(Tipo tipo,Long id,CatalogoRequest data) {
        if(tipo==Tipo.AUTORES)throw bad("Usa los datos del formulario de autores.");
        if(tipo==Tipo.TIPOS && data.sw()==null)throw bad("Indica si el tipo requiere documento: 0 o 1.");
        if(tipo!=Tipo.TIPOS && data.sw()!=null)throw bad("La opción Con documento solo corresponde a los tipos.");
        boolean nuevo=id==null;
        if(nuevo) {
            id=tipo==Tipo.TIPOS?
                    db.queryForObject("insert into tipos(nombre,sw) values(?,?) returning codtipo",Long.class,data.nombre(),data.sw()):
                    db.queryForObject("insert into "+tipo.tabla+"(nombre) values(?) returning "+tipo.clave,Long.class,data.nombre());
        } else {
            bloquear(tipo,id);
            if(tipo==Tipo.TIPOS) {
                boolean incompatible=Boolean.TRUE.equals(db.queryForObject(
                        "select exists(select 1 from tipotex tt join tipos tp using(codtipo) where tt.codtipo=? and tp.sw<>? and ((tt.docum is null and ?=1) or (tt.docum is not null and ?=0)))",
                        Boolean.class,id,data.sw(),data.sw(),data.sw()));
                if(incompatible)throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No puedes cambiar «Con documento»: hay textos de este tipo incompatibles con el nuevo valor. Cambia primero el tipo de esos textos.");
                db.update("update tipos set nombre=?,sw=? where codtipo=?",data.nombre(),data.sw(),id);
            }
            else db.update("update "+tipo.tabla+" set nombre=? where "+tipo.clave+"=?",data.nombre(),id);
        }
        return respuesta(tipo,id,nuevo?"Registro guardado correctamente.":"Registro modificado correctamente.");
    }
    @Transactional
    public Map<String,Object> guardarAutor(Long id,AutorRequest data) {
        boolean nuevo=id==null;
        if(nuevo)id=db.queryForObject("insert into autores(nombre,ap,am,genero) values(?,?,?,?) returning coda",Long.class,
                data.nombre(),data.ap(),data.am(),data.genero());
        else {
            bloquear(Tipo.AUTORES,id);
            db.update("update autores set nombre=?,ap=?,am=?,genero=? where coda=?",data.nombre(),data.ap(),data.am(),data.genero(),id);
        }
        return respuesta(Tipo.AUTORES,id,nuevo?"Autor registrado correctamente.":"Datos del autor modificados correctamente.");
    }
    @Transactional
    public Map<String,Object> estado(Tipo tipo,long id,int estado) {
        if(estado!=0 && estado!=1)throw bad("El estado debe ser 0 (baja) o 1 (activo).");
        bloquear(tipo,id);
        db.update("update "+tipo.tabla+" set estado=? where "+tipo.clave+"=?",estado,id);
        return respuesta(tipo,id,estado==1?"Registro habilitado correctamente.":"Registro dado de baja correctamente.");
    }
    private ResponseStatusException bad(String mensaje) {return new ResponseStatusException(HttpStatus.BAD_REQUEST,mensaje);}
}
