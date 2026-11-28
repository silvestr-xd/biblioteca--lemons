package bo.edu.biblioteca.dto.request;
import jakarta.validation.constraints.*;
import java.util.List;
public record PersonaRequest(
        @NotBlank(message="El nombre es obligatorio.")
        @Size(max=60,message="El nombre admite hasta 60 caracteres.")
        @Pattern(regexp=PersonaRequest.NOMBRE,message="El nombre solo admite letras, espacios, guiones y apóstrofos entre letras.") String nombre,
        @Size(max=40,message="El apellido paterno admite hasta 40 caracteres.")
        @Pattern(regexp=PersonaRequest.NOMBRE,message="El apellido paterno solo admite letras, espacios, guiones y apóstrofos entre letras.") String ap,
        @Size(max=40,message="El apellido materno admite hasta 40 caracteres.")
        @Pattern(regexp=PersonaRequest.NOMBRE,message="El apellido materno solo admite letras, espacios, guiones y apóstrofos entre letras.") String am,
        @NotNull(message="Selecciona el género.") @Pattern(regexp="[FM]",message="El género debe ser F o M.") String genero,
        @NotNull(message="Selecciona el tipo de persona.") @Pattern(regexp="[AP]",message="El tipo de persona debe ser A o P.") String tipoper,
        @Pattern(regexp="[1-9][0-9]{6,7}",message="La cédula debe tener 7 u 8 dígitos, sin espacios ni ceros al inicio.") String cedula,
        @NotNull(message="Envía la lista de teléfonos, aunque esté vacía.")
        List<@NotNull(message="Cada teléfono debe tener exactamente 8 dígitos.")
             @Pattern(regexp="[0-9]{8}",message="Cada teléfono debe tener exactamente 8 dígitos, sin espacios ni código de país.") String> telefonos) {
    private static final String NOMBRE="\\p{L}[\\p{L}\\p{M}]*(?:[ '’-]\\p{L}[\\p{L}\\p{M}]*)*";
    public PersonaRequest {
        nombre=TextoEntrada.nombre(nombre);ap=TextoEntrada.nombre(ap);am=TextoEntrada.nombre(am);
        if(cedula!=null && cedula.isEmpty())cedula=null;
    }
}
