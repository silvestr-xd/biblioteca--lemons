package bo.edu.biblioteca.dto.request;
import jakarta.validation.constraints.*;
public record LoginRequest(
        @NotBlank(message="El usuario es obligatorio.") @Size(max=15,message="El usuario admite hasta 15 caracteres.") String login,
        @NotBlank(message="La contraseña es obligatoria.") @Size(max=128,message="La contraseña excede la longitud permitida para iniciar sesión.") String password) {}
