package bo.edu.biblioteca.dto.request;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CatalogoRequest(
        @NotBlank(message="El nombre es obligatorio.")
        @Size(max=40,message="El nombre admite hasta 40 caracteres.")
        @Pattern(regexp="[^\\p{Cntrl}]+",message="El nombre no admite saltos de línea ni caracteres de control.")
        String nombre,

        @Min(value=0,message="Con documento debe ser 0 o 1.")
        @Max(value=1,message="Con documento debe ser 0 o 1.")
        Integer sw) {

    public CatalogoRequest {
        nombre=TextoEntrada.nombre(nombre);
    }
}
