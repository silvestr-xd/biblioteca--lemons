package bo.edu.biblioteca.dto.request;
import jakarta.validation.constraints.*;
public record AccesoRequest(
        @NotBlank(message="El usuario es obligatorio.")
        @Size(max=15,message="El usuario admite hasta 15 caracteres.")
        @Pattern(regexp="(?:\\p{L}\\p{M}*|[0-9._])+",message="El usuario solo admite letras, números, punto y guion bajo, sin espacios.") String login,
        @NotBlank(message="La contraseña es obligatoria y no puede contener solo espacios.")
        @Size(min=12,max=72,message="La contraseña requiere al menos 12 caracteres y máximo 72 bytes UTF-8.") String password,
        @NotBlank(message="Repite la contraseña.")
        @Size(min=12,max=72,message="La contraseña repetida requiere al menos 12 caracteres y máximo 72 bytes UTF-8.") String repetirPassword) {}
