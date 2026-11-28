package bo.edu.biblioteca.repository;
import bo.edu.biblioteca.model.Usuario;

import org.springframework.data.jpa.repository.*;

public interface Usuarios extends JpaRepository<Usuario, String> {
    @org.springframework.data.jpa.repository.Query(value="select count(*) from usuarios u join personas p on p.codper=u.codper where u.login=:login and p.estado=1",nativeQuery=true)
    int personaActiva(@org.springframework.data.repository.query.Param("login") String login);
}
