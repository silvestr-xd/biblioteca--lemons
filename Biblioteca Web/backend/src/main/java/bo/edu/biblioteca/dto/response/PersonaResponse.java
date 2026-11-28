package bo.edu.biblioteca.dto.response;
import java.util.List;
public record PersonaResponse(long codper,String nombre,String ap,String am,String genero,
        String tipoper,int estado,String cedula,List<String> telefonos,boolean foto,
        String login,Integer estadoUsuario) {}
