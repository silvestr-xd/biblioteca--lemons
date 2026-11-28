package bo.edu.biblioteca.dto.request;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record TextoRequest(
        @NotBlank(message="El título es obligatorio.") @Size(max=150,message="El título admite hasta 150 caracteres.")
        @Pattern(regexp="[^\\x00]*",message="El título contiene un carácter no válido.") String titulo,
        @Size(max=1000,message="El resumen admite hasta 1000 caracteres.")
        @Pattern(regexp="[^\\x00]*",message="El resumen contiene un carácter no válido.") String resumen,
        @Size(max=20,message="El ISBN admite hasta 20 caracteres.")
        @Pattern(regexp="[^\\x00]*",message="El ISBN contiene un carácter no válido.") String isbn,
        @Positive(message="La edición debe ser un entero positivo.") Integer edicion, LocalDate fechapub,
        @NotNull(message="Selecciona un área.") @Positive Long coda,
        @NotNull(message="Selecciona una editorial.") @Positive Long code,
        @NotNull(message="Selecciona un tipo.") @Positive Long codtipo,
        List<@NotNull @Positive Long> autores) {
    public TextoRequest {
        titulo=TextoEntrada.opcional(titulo); resumen=TextoEntrada.opcional(resumen); isbn=TextoEntrada.opcional(isbn);
        if(autores==null) autores=List.of();
    }
}
