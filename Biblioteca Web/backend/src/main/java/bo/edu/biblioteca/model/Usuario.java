package bo.edu.biblioteca.model;

import jakarta.persistence.*;

@Entity
@Table(name = "usuarios")
public class Usuario {
    @Id
    @Column(length = 15)
    public String login;
    @Column(nullable = false, length = 200)
    public String passwd;
    @Column(nullable = false)
    public int estado;
    @Column(nullable = false, length = 150)
    public String nombre;
}
