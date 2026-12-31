package org.certificaciones.funproeibbackend.application.usuarios.dto;

import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCivil;
import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private Boolean verificadaAutomaticamente;
    private Boolean debeCambiarPassword;

    // Con valor = se le pidió corregir las fotos del carnet y todavía no lo hizo.
    private String motivoCorreccion;
    private LocalDateTime correccionVence;

    // Solo con valor real para EVALUADOR; ya son los permisos EFECTIVOS (ver permisosEfectivos), no el crudo de BD.
    private Set<Permiso> permisos;

    // Solo con valor real para EVALUADOR; vacío significa "sin restricción, ve todos los programas".
    private Set<Long> programasAsignados;

    // Solo viene con valor en la respuesta de login.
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
