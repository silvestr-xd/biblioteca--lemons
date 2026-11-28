package bo.edu.biblioteca.service;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FotografiasService {
    private final Path directory;
    public FotografiasService(@Value("${BIBLIOTECA_UPLOAD_DIR:uploads}") String directory) {
        this.directory=Path.of(directory).toAbsolutePath().normalize();
    }
    public ResponseEntity<byte[]> obtener(String name) throws IOException {
        if(name==null || !name.matches("[a-f0-9-]{36}\\.jpg") || !Files.isRegularFile(directory.resolve(name)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"No hay una fotografía disponible.");
        return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).cacheControl(CacheControl.noStore()).body(Files.readAllBytes(directory.resolve(name)));
    }
    public String guardar(MultipartFile file) throws IOException {
        if(file.isEmpty() || file.getSize()>2*1024*1024) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona una fotografía de hasta 2 MB.");
        BufferedImage source;
        try(var stream=ImageIO.createImageInputStream(new ByteArrayInputStream(file.getBytes()))) {
            var readers=ImageIO.getImageReaders(stream);
            if(!readers.hasNext()) throw invalid();
            var reader=readers.next();
            try {
                reader.setInput(stream,true,true);
                if(!Set.of("png","jpeg","jpg").contains(reader.getFormatName().toLowerCase(Locale.ROOT))) throw invalid();
                int width=reader.getWidth(0),height=reader.getHeight(0);
                if(width<1 || height<1 || width>4096 || height>4096) throw invalid();
                source=reader.read(0);if(source==null) throw invalid();
            } finally {reader.dispose();}
        } catch(IOException e) {throw invalid();}
        BufferedImage image=new BufferedImage(256,256,BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics=image.createGraphics();
        try {
            graphics.setColor(Color.WHITE);graphics.fillRect(0,0,256,256);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            double scale=Math.min(256.0/source.getWidth(),256.0/source.getHeight());
            int width=Math.max(1,(int)(source.getWidth()*scale)),height=Math.max(1,(int)(source.getHeight()*scale));
            graphics.drawImage(source,(256-width)/2,(256-height)/2,width,height,null);
        } finally {graphics.dispose();}
        Files.createDirectories(directory);
        String name=UUID.randomUUID()+".jpg";Path destination=directory.resolve(name);
        try {if(!ImageIO.write(image,"jpg",destination.toFile())) throw new IOException("No se pudo guardar la imagen");}
        catch(IOException e) {Files.deleteIfExists(destination);throw e;}
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if(status!=STATUS_COMMITTED) try {Files.deleteIfExists(destination);} catch(IOException e) {
                    org.slf4j.LoggerFactory.getLogger(FotografiasService.class).warn("No se pudo retirar la fotografía de una operación cancelada",e);
                }
            }
        });
        return name;
    }
    private ResponseStatusException invalid() {return new ResponseStatusException(HttpStatus.BAD_REQUEST,"Selecciona una imagen PNG o JPEG válida de hasta 4096 píxeles por lado.");}
}
