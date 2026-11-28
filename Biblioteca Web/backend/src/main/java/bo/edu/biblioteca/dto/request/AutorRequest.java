package bo.edu.biblioteca.dto.request;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AutorRequest(
        @NotBlank(message="El nombre es obligatorio.")
        @Size(max=60, message="El nombre admite hasta 60 caracteres.")
        @Pattern(regexp=AutorRequest.NOMBRE,message="Nombre no válido. Ingresa al menos 3 letras; usa espacios, guiones o apóstrofos solo entre letras.") String nombre,
        
        @Size(max=40,message="El apellido paterno admite hasta 40 caracteres.")
        @Pattern(regexp=AutorRequest.NOMBRE,message="El apellido paterno debe tener al menos 3 letras; usa espacios, guiones o apóstrofos solo entre letras.") String ap,
        
        @Size(max=40,message="El apellido materno admite hasta 40 caracteres.")
        @Pattern(regexp=AutorRequest.NOMBRE,message="El apellido materno debe tener al menos 3 letras; usa espacios, guiones o apóstrofos solo entre letras.") String am,
        
        @NotBlank(message="El género es obligatorio.")
        @Pattern(regexp="[FM]",message="El género debe ser F o M.") String genero) {
    private static final String NOMBRE="(?=(?:[^\\p{L}]*\\p{L}){3})\\p{L}[\\p{L}\\p{M}]*(?:[ '’-]\\p{L}[\\p{L}\\p{M}]*)*";
    @AssertTrue(message="Ingresa al menos un apellido: paterno o materno.")
    public boolean isApellidoPresente() { return ap!=null || am!=null; }
    public AutorRequest {
        nombre=TextoEntrada.nombre(nombre);ap=TextoEntrada.nombre(ap);am=TextoEntrada.nombre(am);
        if("".equals(genero))genero=null;
    }
}
