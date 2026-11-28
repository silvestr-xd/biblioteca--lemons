package bo.edu.biblioteca.service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentosService {
    private final Path directorio;
    public DocumentosService(@Value("${BIBLIOTECA_UPLOAD_DIR:uploads}") String base) {
        directorio=Path.of(base).toAbsolutePath().normalize().resolve("documentos");
    }
    public static String nombreVisible(String clave) {
        return clave!=null && clave.length()>38 && clave.substring(36,38).equals("--")?clave.substring(38):clave;
    }
    private Path archivo(String clave) {
        if(clave==null || clave.contains("/") || clave.contains("\\") || clave.equals(".") || clave.equals(".."))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Documento no disponible.");
        return directorio.resolve(clave);
    }
    public String guardar(MultipartFile file) throws IOException {
        if(file.isEmpty() || file.getSize()>20L*1024*1024)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona un documento no vacío de hasta 20 MB.");
        String nombre=file.getOriginalFilename();
        if(nombre==null) nombre="";
        nombre=nombre.replace('\\','/'); nombre=nombre.substring(nombre.lastIndexOf('/')+1).strip();
        if(nombre.isBlank() || nombre.length()>160 || nombre.matches(".*[<>:\"|?*].*") || nombre.chars().anyMatch(Character::isISOControl)
                || nombre.endsWith(".") || nombre.getBytes(StandardCharsets.UTF_8).length>210)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Elige un archivo con un nombre válido de hasta 160 caracteres.");
        Files.createDirectories(directorio);
        String clave=UUID.randomUUID()+"--"+nombre;
        Path destino=archivo(clave);
        try(var in=file.getInputStream()) { Files.copy(in,destino); }
        catch(IOException e) { Files.deleteIfExists(destino);throw e; }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCompletion(int status){if(status==STATUS_ROLLED_BACK) eliminar(destino);}
        });
        return clave;
    }
    public void retirarAlConfirmar(String clave) {
        if(clave==null)return;
        Path path=archivo(clave);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
            @Override public void afterCommit(){eliminar(path);}
        });
    }
    private void eliminar(Path path) {
        try {Files.deleteIfExists(path);} catch(IOException e){org.slf4j.LoggerFactory.getLogger(getClass()).warn("No se pudo retirar el documento anterior.",e);}
    }
    private Path existente(String clave) {
        Path path=archivo(clave);
        if(!directorio.equals(path.getParent()) || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No se encontró el documento.");
        return path;
    }
    public MediaType tipoVista(String clave) throws IOException {
        Path path = existente(clave);
        byte[] firma;
        try (var entrada = Files.newInputStream(path)) {
            firma = entrada.readNBytes(8);
        }
        String inicio = new String(firma, StandardCharsets.ISO_8859_1);
        if (inicio.startsWith("%PDF-")) return MediaType.APPLICATION_PDF;
        if (inicio.equals("\u0089PNG\r\n\u001a\n")) return MediaType.IMAGE_PNG;
        if (inicio.startsWith("\u00ff\u00d8\u00ff")) return MediaType.IMAGE_JPEG;
        if (nombreVisible(clave).toLowerCase(java.util.Locale.ROOT).endsWith(".txt"))
            return new MediaType("text","plain",StandardCharsets.UTF_8);
        return MediaType.APPLICATION_OCTET_STREAM;
    }
    public ResponseEntity<Resource> visualizar(String clave) throws IOException {
        MediaType tipo = tipoVista(clave);
        if (MediaType.APPLICATION_OCTET_STREAM.equals(tipo)) return descargar(clave);
        return ResponseEntity.ok().contentType(tipo).cacheControl(CacheControl.noStore())
                .header("Content-Security-Policy","frame-ancestors 'self'")
                .header("X-Content-Type-Options","nosniff")
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.inline().filename(nombreVisible(clave),StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(existente(clave)));
    }
    public ResponseEntity<Resource> descargar(String clave) {
        Path path=existente(clave);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(nombreVisible(clave),StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(path));
    }
}
