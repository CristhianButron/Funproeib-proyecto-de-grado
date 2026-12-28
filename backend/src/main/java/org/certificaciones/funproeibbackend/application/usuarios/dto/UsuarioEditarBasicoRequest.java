package org.certificaciones.funproeibbackend.application.usuarios.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

// Edición rápida desde el panel admin: solo nombre/apellidos/CI, sirve para cualquier rol (a diferencia de UsuarioActualizarRequest).
@Data
public class UsuarioEditarBasicoRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80)
    private String nombre;

    @NotBlank(message = "El apellido paterno es obligatorio")
    @Size(max = 80)
    private String apellidoPaterno;

    @Size(max = 80)
    private String apellidoMaterno;

    @NotBlank(message = "El CI es obligatorio")
    @Size(max = 20)
    @Pattern(regexp = "^[0-9]+$", message = "El CI debe contener solo números")
    private String ci;

    @Size(max = 10)
    private String ciExtension;
}
