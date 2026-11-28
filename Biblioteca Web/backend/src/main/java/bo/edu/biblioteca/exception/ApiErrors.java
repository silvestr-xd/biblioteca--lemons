package bo.edu.biblioteca.exception;
import bo.edu.biblioteca.dto.response.ApiResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

@RestControllerAdvice
public class ApiErrors {
    private static final org.slf4j.Logger log=org.slf4j.LoggerFactory.getLogger(ApiErrors.class);
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    ResponseEntity<?> conflict(org.springframework.dao.DataIntegrityViolationException e) {
        String mensaje=duplicado(e);
        return error(409,mensaje!=null?mensaje:"Los datos entran en conflicto con otro registro. Revisa los valores únicos y las relaciones.");
    }
    @ExceptionHandler(org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class)
    ResponseEntity<?> type() {return error(400,"El identificador enviado no es válido.");}
    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<?> method() {return error(405,"Método no permitido para esta operación.");}
    @ExceptionHandler(org.springframework.web.HttpMediaTypeNotSupportedException.class)
    ResponseEntity<?> contentType() {return error(415,"El tipo de contenido enviado no es válido.");}
    @ExceptionHandler(Exception.class)
    ResponseEntity<?> unexpected(Exception e) {
        String mensaje=duplicado(e);
        if(mensaje!=null)return error(409,mensaje);
        log.error("No se pudo completar la solicitud",e);return error(500,"No se pudo completar la operación en el servidor.");
    }
    private String duplicado(Throwable error) {
        for(Throwable causa=error;causa!=null;causa=causa.getCause()) {
            if(!(causa instanceof java.sql.SQLException sql) || !"23505".equals(sql.getSQLState()))continue;
            String texto=java.util.Objects.toString(sql.getMessage(),"");
            for(var entrada:java.util.Map.of(
                    "AREAS","Ya existe un área con ese nombre.",
                    "EDITORIALES","Ya existe una editorial con ese nombre.",
                    "TIPOS","Ya existe un tipo con ese nombre.",
                    "ROLES","Ya existe un rol con ese nombre.",
                    "MENUS","Ya existe un menú con ese nombre.",
                    "AUTORES","Ya existe un autor con ese nombre completo.",
                    "TEXTOS","Ya existe un texto con ese título, editorial, edición y tipo.").entrySet()) {
                if(texto.contains("BIBLIOTECA_DUPLICADO_"+entrada.getKey()))
                    return entrada.getValue()+" Revisa los registros activos y dados de baja.";
            }
            if(texto.contains("rol_nombre_unico"))return "Ya existe un rol con ese nombre.";
        }
        return null;
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> validation(MethodArgumentNotValidException exception) {
        var fields=new java.util.LinkedHashMap<String,String>();
        exception.getBindingResult().getFieldErrors().stream()
                .sorted(java.util.Comparator.comparing(org.springframework.validation.FieldError::getField)
                        .thenComparing(e->"NotBlank".equals(e.getCode()) || "NotNull".equals(e.getCode())?0:1))
                .forEach(e->fields.putIfAbsent(e.getField(),e.getDefaultMessage()==null?"Revisa este campo.":e.getDefaultMessage()));
        String message=fields.isEmpty()?"Revisa los datos enviados.":String.join(" ",new java.util.LinkedHashSet<>(fields.values()));
        var body=ApiResponse.mensaje(400,message);body.put("errores",fields);
        return ResponseEntity.badRequest().body(body);
    }
    @ExceptionHandler({HttpMessageNotReadableException.class,MissingServletRequestPartException.class}) ResponseEntity<?> malformed() {return error(400,"Los datos enviados no tienen el formato requerido.");}
    @ExceptionHandler(MaxUploadSizeExceededException.class) ResponseEntity<?> size(MaxUploadSizeExceededException e, jakarta.servlet.http.HttpServletRequest request) {
        return error(413,request.getRequestURI().startsWith("/api/textos")?"El documento supera el límite de 20 MB.":"La fotografía supera el límite de 2 MB.");
    }
    @ExceptionHandler(NoResourceFoundException.class) ResponseEntity<?> missing() {return error(404,"El recurso solicitado no existe.");}
    @ExceptionHandler(ResponseStatusException.class) ResponseEntity<?> status(ResponseStatusException e) {return error(e.getStatusCode().value(),e.getReason()==null?"Operación no permitida.":e.getReason());}
    private ResponseEntity<?> error(int status,String text) {return ResponseEntity.status(status).body(ApiResponse.mensaje(status,text));}
}
