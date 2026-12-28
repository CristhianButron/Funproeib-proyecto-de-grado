package org.certificaciones.funproeibbackend.application.usuarios.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.certificaciones.funproeibbackend.domain.validation.ValidacionConstantes;

// No pide la contraseña actual: solo para el cambio obligatorio del primer ingreso (requiere debeCambiarPassword=true).
@Data
public class CambiarPasswordObligatorioRequest {

    @NotNull(message = "El usuario es obligatorio")
    private Long idUsuario;

    @NotBlank(message = "La nueva contraseña es obligatoria")
    @Size(min = 8, message = "La nueva contraseña debe tener al menos 8 caracteres")
    @Pattern(regexp = ValidacionConstantes.REGEX_PASSWORD_SEGURA,
            message = ValidacionConstantes.MENSAJE_PASSWORD_SEGURA)
    private String contrasenaNueva;
}
