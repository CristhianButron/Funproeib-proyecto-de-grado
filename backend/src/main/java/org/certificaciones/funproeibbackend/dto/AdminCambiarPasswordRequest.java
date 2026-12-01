package org.certificaciones.funproeibbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.certificaciones.funproeibbackend.util.ValidacionConstantes;

/**
 * A diferencia de CambiarPasswordRequest, lo usa un ADMIN para fijarle una
 * contraseña nueva a otra cuenta (EVALUADOR o POSTULANTE) sin conocer ni
 * pedir la actual -pensado para cuando la persona la olvidó-. La persona la
 * usa directamente, sin el cambio obligatorio del primer ingreso.
 */
@Data
public class AdminCambiarPasswordRequest {

    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 8, message = "La nueva contraseña debe tener al menos 8 caracteres")
    @Pattern(regexp = ValidacionConstantes.REGEX_PASSWORD_SEGURA,
            message = ValidacionConstantes.MENSAJE_PASSWORD_SEGURA)
    private String contrasenaNueva;
}
