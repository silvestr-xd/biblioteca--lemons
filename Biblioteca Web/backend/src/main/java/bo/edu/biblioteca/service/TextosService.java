package bo.edu.biblioteca.service;

import bo.edu.biblioteca.dto.request.TextoRequest;
import bo.edu.biblioteca.dto.response.ApiResponse;
import java.io.IOException;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TextosService {
    private final JdbcTemplate db;
    private final DocumentosService documentos;
    public TextosService(JdbcTemplate db,DocumentosService documentos){this.db=db;this.documentos=documentos;}

    private static final String FROM="""
        from textos t join areas a on a.coda=t.coda join editoriales e on e.code=t.code
        join tipotex tt on tt.codt=t.codt join tipos tp on tp.codtipo=tt.codtipo
        """;
    private static final String CAMPOS="""
        select t.codt,t.titulo,t.resumen,t.isbn,t.edicion,cast(t.fechapub as text) as fechapub,
               t.coda,t.code,t.estado,a.nombre as area,e.nombre as editorial,tp.codtipo,tp.nombre as tipo,tp.sw,tt.docum
        """;
    public Map<String,Object> opciones(boolean conAutores){
        var r=ApiResponse.mensaje(200,"Catálogos consultados.");
        r.put("areas",db.queryForList("select coda as id,nombre,estado from areas order by lower(nombre),coda"));
        r.put("editoriales",db.queryForList("select code as id,nombre,estado from editoriales order by lower(nombre),code"));
        r.put("tipos",db.queryForList("select codtipo as id,nombre,estado,sw from tipos order by lower(nombre),codtipo"));
        if(conAutores)r.put("autores",db.queryForList("select coda as id,concat_ws(' ',nombre,ap,am) as nombre,estado from autores order by lower(nombre),coda"));
        return r;
    }
    static ResponseStatusException bad(String s){return new ResponseStatusException(HttpStatus.BAD_REQUEST,s);}
    static ResponseStatusException falta(String s){return new ResponseStatusException(HttpStatus.NOT_FOUND,s);}
    static Map<String,Object> pagina(long total,int solicitada,int tamano){
        if(solicitada<1)throw bad("La página debe ser mayor que cero.");
        int paginas=(int)Math.max(1,(total+tamano-1)/tamano);
        var r=ApiResponse.mensaje(200,"Consulta realizada correctamente.");
        r.put("total",total);r.put("pagina",Math.min(solicitada,paginas));r.put("totalPaginas",paginas);r.put("tamanoPagina",tamano);return r;
    }
    public Map<String,Object> listar(String filtro,String estado,Long area,Long editorial,Long tipo,int pagina){
        if(filtro.length()>200 || !Set.of("1","0","todos").contains(estado))throw bad("Revisa los filtros.");
        List<Object> args=new ArrayList<>();
        String where=" where true";
        if(!filtro.isBlank()){
            where+="""
                 and (position(lower(?) in lower(t.titulo))>0 or exists(select 1 from escriben es join autores au on au.coda=es.coda
                 where es.codt=t.codt and (position(lower(?) in lower(concat_ws(' ',au.nombre,au.ap,au.am)))>0
                 or position(lower(?) in lower(concat_ws(' ',au.ap,au.am,au.nombre)))>0)))
                """;
            for(int i=0;i<3;i++)args.add(filtro.strip());
        }
        if(!estado.equals("todos")){where+=" and t.estado=?";args.add(Integer.valueOf(estado));}
        if(area!=null){where+=" and t.coda=?";args.add(area);}
        if(editorial!=null){where+=" and t.code=?";args.add(editorial);}
        if(tipo!=null){where+=" and tt.codtipo=?";args.add(tipo);}
        long total=db.queryForObject("select count(*) "+FROM+where,Long.class,args.toArray());
        var result=pagina(total,pagina,15);args.add(((int)result.get("pagina")-1)*15L);
        var rows=db.queryForList(CAMPOS+FROM+where+" order by lower(t.titulo),t.codt limit 15 offset ?",args.toArray());
        for(var row:rows)visible(row);
        result.put("registros",rows);return result;
    }
    private void visible(Map<String,Object> r){r.put("docum",DocumentosService.nombreVisible((String)r.get("docum")));}
    private Map<String,Object> fila(long id,boolean lock){
        return db.queryForList(CAMPOS+FROM+" where t.codt=?"+(lock?" for update of t":""),id).stream().findFirst().orElseThrow(()->falta("El texto no existe."));
    }
    public String claveDocumento(long id){return (String)fila(id,false).get("docum");}
    public Map<String,Object> detalle(long id,String mensaje){
        var row=fila(id,false);visible(row);
        row.put("autores",db.queryForList("select a.coda as id,concat_ws(' ',a.nombre,a.ap,a.am) as nombre,a.estado from escriben e join autores a on a.coda=e.coda where e.codt=? order by lower(a.nombre),a.coda",id));
        var r=ApiResponse.mensaje(200,mensaje);r.put("registro",row);return r;
    }
    private void validarCatalogo(String tabla,String clave,long id,boolean asignado,String etiqueta){
        if(db.queryForList("select 1 from "+tabla+" where "+clave+"=? and (estado=1 or ?) for share",Integer.class,id,asignado).isEmpty())
            throw bad("Selecciona "+etiqueta+" disponible.");
    }
    @Transactional(rollbackFor=IOException.class)
    public Map<String,Object> guardar(Long id,TextoRequest d,MultipartFile archivo) throws IOException {
        db.execute("select pg_advisory_xact_lock(19208,1011)");
        boolean nuevo=id==null;
        var anterior=nuevo?Collections.<String,Object>emptyMap():fila(id,true);
        boolean duplicado=Boolean.TRUE.equals(db.queryForObject("""
                select exists(select 1 from textos t join tipotex tt on tt.codt=t.codt
                where biblioteca_clave(t.titulo)=biblioteca_clave(?) and t.code=?
                  and t.edicion is not distinct from cast(? as integer) and tt.codtipo=? and t.codt<>?)
                """,Boolean.class,d.titulo(),d.code(),d.edicion(),d.codtipo(),nuevo?0L:id));
        if(duplicado)throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Ya existe un texto con ese título, editorial, edición y tipo. Revisa los registros activos y dados de baja.");
        validarCatalogo("areas","coda",d.coda(),d.coda().equals(anterior.get("coda")),"un área");
        validarCatalogo("editoriales","code",d.code(),d.code().equals(anterior.get("code")),"una editorial");
        boolean mismoTipo=d.codtipo().equals(anterior.get("codtipo"));
        validarCatalogo("tipos","codtipo",d.codtipo(),mismoTipo,"un tipo");
        int sw=db.queryForObject("select sw from tipos where codtipo=?",Integer.class,d.codtipo());
        var anteriores=nuevo?Set.<Long>of():new HashSet<>(db.queryForList("select coda from escriben where codt=?",Long.class,id));
        if(new HashSet<>(d.autores()).size()!=d.autores().size())throw bad("No repitas autores.");
        for(long autor:d.autores())validarCatalogo("autores","coda",autor,anteriores.contains(autor),"un autor");
        String previa=(String)anterior.get("docum"),doc=null;
        if(sw==1){
            if(archivo!=null)doc=documentos.guardar(archivo);
            else if(mismoTipo && previa!=null)doc=previa;
            else throw bad("El tipo seleccionado requiere un documento digital.");
        } else if(archivo!=null)throw bad("Este tipo de texto no lleva documento digital.");
        if(nuevo){
            id=db.queryForObject("insert into textos(titulo,resumen,isbn,edicion,fechapub,coda,code) values(?,?,?,?,?,?,?) returning codt",
                    Long.class,d.titulo(),d.resumen(),d.isbn(),d.edicion(),d.fechapub(),d.coda(),d.code());
        } else {
            db.update("update textos set titulo=?,resumen=?,isbn=?,edicion=?,fechapub=?,coda=?,code=? where codt=?",
                    d.titulo(),d.resumen(),d.isbn(),d.edicion(),d.fechapub(),d.coda(),d.code(),id);
            db.update("delete from escriben where codt=?",id);
            db.update("delete from tipotex where codt=?",id);
        }
        db.update("insert into tipotex(codt,codtipo,docum) values(?,?,?)",id,d.codtipo(),doc);
        for(long autor:d.autores())db.update("insert into escriben(codt,coda) values(?,?)",id,autor);
        if(previa!=null && !previa.equals(doc))documentos.retirarAlConfirmar(previa);
        return detalle(id,nuevo?"Texto registrado correctamente.":"Texto modificado correctamente.");
    }
    @Transactional
    public Map<String,Object> estado(long id,int valor){
        if(db.update("update textos set estado=? where codt=?",valor,id)==0)throw falta("El texto no existe.");
        return detalle(id,valor==1?"Texto habilitado.":"Texto dado de baja.");
    }
}
