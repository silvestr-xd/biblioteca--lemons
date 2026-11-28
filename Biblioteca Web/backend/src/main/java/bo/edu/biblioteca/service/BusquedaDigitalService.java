package bo.edu.biblioteca.service;

import bo.edu.biblioteca.dto.response.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusquedaDigitalService {
    private static final int POR_PAGINA = 10;
    private static final String PUBLICADOS = """
             from textos t join tipotex tt on tt.codt=t.codt join tipos tp on tp.codtipo=tt.codtipo
             join areas a on a.coda=t.coda join editoriales e on e.code=t.code
             where t.estado=1 and tp.estado=1 and tp.sw=1 and nullif(trim(tt.docum),'') is not null
            """;
    private static final String AUTORES = """
             from escriben es join autores au on au.coda=es.coda where es.codt=t.codt
            """;
    private final JdbcTemplate db;

    public BusquedaDigitalService(JdbcTemplate db) {
        this.db = db;
    }

    private List<Map<String,Object>> opciones(String id, String nombre) {
        return db.queryForList("select distinct " + id + " as id, " + nombre + " as nombre " +
                PUBLICADOS + " order by nombre, id");
    }

    public Map<String,Object> opciones() {
        var respuesta = ApiResponse.mensaje(200, "Filtros de la biblioteca digital consultados.");
        respuesta.put("areas", opciones("a.coda", "a.nombre"));
        respuesta.put("editoriales", opciones("e.code", "e.nombre"));
        respuesta.put("tipos", opciones("tp.codtipo", "tp.nombre"));
        return respuesta;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Map<String,Object> buscar(String titulo, String autor, Long area, Long editorial, Long tipo, int pagina) {
        if (titulo.length() > 150 || autor.length() > 142)
            throw TextosService.bad("El título admite hasta 150 caracteres y el autor hasta 142.");
        var condiciones = new StringBuilder(PUBLICADOS);
        var valores = new ArrayList<Object>();
        if (!titulo.isBlank()) {
            condiciones.append(" and position(lower(?) in lower(t.titulo)) > 0");
            valores.add(titulo.strip());
        }
        if (!autor.isBlank()) {
            condiciones.append(" and exists (select 1 ").append(AUTORES).append("""
                     and (position(lower(?) in lower(concat_ws(' ',au.nombre,au.ap,au.am))) > 0
                       or position(lower(?) in lower(concat_ws(' ',au.ap,au.am,au.nombre))) > 0))
                    """);
            valores.add(autor.strip());
            valores.add(autor.strip());
        }
        agregarFiltro(condiciones, valores, "t.coda", area);
        agregarFiltro(condiciones, valores, "t.code", editorial);
        agregarFiltro(condiciones, valores, "tp.codtipo", tipo);
        long total = db.queryForObject("select count(*) " + condiciones, Long.class, valores.toArray());
        var respuesta = TextosService.pagina(total, pagina, POR_PAGINA);
        valores.add(POR_PAGINA);
        valores.add(((int) respuesta.get("pagina") - 1L) * POR_PAGINA);
        String campos = """
                select t.codt,t.titulo,cast(t.fechapub as text) as fecha,a.nombre as area,
                       e.nombre as editorial,tp.nombre as tipo,
                       (select string_agg(concat_ws(' ',au.nombre,au.ap,au.am), ', ' order by au.ap,au.am,au.nombre,au.coda)
                """ + AUTORES + ") as autores ";
        respuesta.put("registros", db.queryForList(campos + condiciones +
                " order by lower(t.titulo),t.codt limit ? offset ?", valores.toArray()));
        return respuesta;
    }

    private void agregarFiltro(StringBuilder sql, List<Object> valores, String columna, Long codigo) {
        if (codigo == null) return;
        if (codigo < 1) throw TextosService.bad("Selecciona un filtro válido.");
        sql.append(" and ").append(columna).append("=?");
        valores.add(codigo);
    }

    public record Ejemplar(String titulo, String clave) {}

    public Ejemplar ejemplar(long id) {
        return db.query("select t.titulo,tt.docum " + PUBLICADOS + " and t.codt=?",
                (fila, n) -> new Ejemplar(fila.getString("titulo"), fila.getString("docum")), id)
                .stream().findFirst().orElseThrow(() -> TextosService.falta("El ejemplar digital no está disponible."));
    }
}
