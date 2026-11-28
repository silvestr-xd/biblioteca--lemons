package bo.edu.biblioteca.dto.response;

public record CatalogoResponse(
        long id,
        String nombre,
        String ap,
        String am,
        String genero,
        int estado,
        Integer sw) {}
