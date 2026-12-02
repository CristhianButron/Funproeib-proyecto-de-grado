package org.certificaciones.funproeibbackend.dto;

import org.certificaciones.funproeibbackend.model.enums.EstadoCivil;
import org.certificaciones.funproeibbackend.model.enums.Genero;
import org.certificaciones.funproeibbackend.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.model.enums.Permiso;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Data
@Builder
public class UsuarioResponse {
    private Long id;
    private String nombre;
    private String apellidoPaterno;
    private String apellidoMaterno;
    private String nombreCompleto;
    private String correo;
    private String ci;
    private String ciExtension;
    private RolUsuario rol;
    private LocalDate fechaRegistro;
    private Boolean activo;
    private Boolean emailVerificado;
    private Boolean identidadVerificada;
    private Boolean debeCambiarPassword;

    // Solo tiene valores reales para EVALUADOR (para ADMIN y POSTULANTE
    // queda vacío: el primero tiene todo por su rol, el segundo nunca usa
    // estos permisos). Ya son los permisos EFECTIVOS (ver
    // UsuarioServiceImpl.permisosEfectivos), no el crudo guardado en BD.
    private Set<Permiso> permisos;

    // Solo tiene valores reales para EVALUADOR. Es el conjunto CRUDO (no un
    // "efectivo" con default): vacío significa literalmente "sin
    // restricción, ve todos los programas" (ver Usuario.programasAsignados).
    private Set<Long> programasAsignados;

    // Solo viene con valor en la respuesta de login; en el resto de los
    // endpoints (perfil, listados, etc.) queda null y no se usa.
    private String token;

    // Perfil del postulante
    private Genero genero;
    private LocalDate fechaNacimiento;
    private Integer edad;
    private String autoidentificacionEtnica;
    private NivelEducativo nivelEducativo;
    private Long idCiudad;
    private String ciudad;
    private Long idPais;
    private String pais;
    private String telefono;
    private EstadoCivil estadoCivil;
    private Long idCiudadNacimiento;
    private String ciudadNacimiento;
    private Long idPaisNacimiento;
    private String paisNacimiento;
    private String provinciaNacimiento;
    private String direccionDomicilio;
    private List<String> carreras;
}
