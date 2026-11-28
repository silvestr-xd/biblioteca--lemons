package bo.edu.biblioteca.controller;

import bo.edu.biblioteca.dto.response.ApiResponse;
import bo.edu.biblioteca.service.BusquedaDigitalService;
import bo.edu.biblioteca.service.DocumentosService;
import java.io.IOException;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/digitales")
public class BusquedaDigitalController {
    private final BusquedaDigitalService busqueda;
    private final DocumentosService documentos;

    public BusquedaDigitalController(BusquedaDigitalService busqueda, DocumentosService documentos) {
        this.busqueda = busqueda;
        this.documentos = documentos;
    }

    @GetMapping("/opciones")
    public Map<String,Object> opciones() {
        return busqueda.opciones();
    }

    @GetMapping
    public Map<String,Object> buscar(@RequestParam(defaultValue="") String titulo,
            @RequestParam(defaultValue="") String autor, @RequestParam(required=false) Long area,
            @RequestParam(required=false) Long editorial, @RequestParam(required=false) Long tipo,
            @RequestParam(defaultValue="1") int pagina) {
        return busqueda.buscar(titulo, autor, area, editorial, tipo, pagina);
    }

    @GetMapping("/{id}")
    public Map<String,Object> detalle(@PathVariable long id) throws IOException {
        var ejemplar = busqueda.ejemplar(id);
        var respuesta = ApiResponse.mensaje(200, "Ejemplar digital consultado.");
        respuesta.put("titulo", ejemplar.titulo());
        respuesta.put("nombreArchivo", DocumentosService.nombreVisible(ejemplar.clave()));
        respuesta.put("vista", documentos.tipoVista(ejemplar.clave()).toString());
        return respuesta;
    }

    @GetMapping("/{id}/vista")
    public ResponseEntity<Resource> vista(@PathVariable long id) throws IOException {
        return documentos.visualizar(busqueda.ejemplar(id).clave());
    }

    @GetMapping("/{id}/descarga")
    public ResponseEntity<Resource> descargar(@PathVariable long id) {
        return documentos.descargar(busqueda.ejemplar(id).clave());
    }
}
