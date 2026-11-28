package bo.edu.biblioteca.dto.response;
import java.util.List;
public record UsuarioResponse(String fecha,String estado,String mensaje,Long cedula,String user,String username,
        String token,String token_type,long expires_in,List<Rol> roles,Long rolActivo,List<Menu> menus,boolean foto) {
    public record Rol(long codr,String nombre) {}
    public record Proceso(long codp,String nombre,String enlace) {}
    public record Menu(long codm,String nombre,List<Proceso> procesos) {}
}
