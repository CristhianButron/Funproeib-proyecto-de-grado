package org.certificaciones.funproeibbackend.application.usuarios.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.Set;

// ADMIN crea la cuenta directamente (sin carnet ni verificación de correo); queda activa con contraseña temporal.
@Data
public class UsuarioCrearRequest {

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80)
    private String nombre;

    @NotBlank(message = "El apellido paterno es obligatorio")
    @Size(max = 80)
    private String apellidoPaterno;

    @Size(max = 80)
    private String apellidoMaterno;

    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no tiene un formato válido")
    private String correo;

    @NotBlank(message = "El CI es obligatorio")
    @Size(max = 20)
    @Pattern(regexp = "^[0-9]+$", message = "El CI debe contener solo números")
    private String ci;

    @Size(max = 10)
    private String ciExtension;

    @NotNull(message = "El rol es obligatorio")
    private RolUsuario rol;

    // Solo aplica si rol == EVALUADOR; vacío/null usa los permisos por defecto (ver permisosEfectivos).
    private Set<Permiso> permisos;
}
