package org.certificaciones.funproeibbackend.model;

import org.certificaciones.funproeibbackend.model.enums.EstadoCivil;
import org.certificaciones.funproeibbackend.model.enums.Genero;
import org.certificaciones.funproeibbackend.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.model.enums.Permiso;
import org.certificaciones.funproeibbackend.model.enums.RolUsuario;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 80)
    private String nombre;

    @Column(name = "apellido_paterno", nullable = false, length = 80)
    private String apellidoPaterno;

    @Column(name = "apellido_materno", length = 80)
    private String apellidoMaterno;

    @Column(name = "correo", nullable = false, unique = true, length = 100)
    private String correo;

    @Column(name = "contrasena_hash", nullable = false, length = 255)
    private String contrasenaHash;

    @Column(name = "ci", nullable = false, unique = true, length = 20)
    private String ci;

    @Column(name = "ci_extension", length = 10)
    private String ciExtension;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false, length = 20)
    private RolUsuario rol;

    @Column(name = "fecha_registro", nullable = false)
    private LocalDate fechaRegistro;

    @Column(name = "activo")
    @Builder.Default
    private Boolean activo = true;

    // --- Verificación de correo y contraseña temporal ---

    @Column(name = "email_verificado")
    @Builder.Default
    private Boolean emailVerificado = false;

    @Column(name = "token_verificacion", length = 100)
    private String tokenVerificacion;

    @Column(name = "token_verificacion_expira")
    private LocalDateTime tokenVerificacionExpira;

    @Column(name = "debe_cambiar_password")
    @Builder.Default
    private Boolean debeCambiarPassword = false;

    // --- Bloqueo temporal por intentos fallidos de login (ver
    // UsuarioServiceImpl.login) ---

    // Nullable: las cuentas creadas antes de este cambio quedan en NULL, por
    // eso login() siempre debe tratar null como 0 en vez de asumirlo.
    @Column(name = "intentos_fallidos")
    private Integer intentosFallidos;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    // --- Recuperación de contraseña olvidada ---

    @Column(name = "token_recuperacion", length = 100)
    private String tokenRecuperacion;

    @Column(name = "token_recuperacion_expira")
    private LocalDateTime tokenRecuperacionExpira;

    // --- Verificación de identidad (carnet) ---
    // Toda cuenta POSTULANTE se registra con el anverso/reverso de su carnet
    // (ver UsuarioServiceImpl.registrar). Hasta que un Administrador la
    // verifique, la cuenta queda "en revisión": no puede iniciar sesión (ver
    // UsuarioServiceImpl.login), así que tampoco puede postular. Si el
    // Administrador la rechaza, no queda un estado "rechazada" guardado acá:
    // la cuenta se elimina por completo (ver UsuarioServiceImpl.rechazarIdentidad).

    @Column(name = "identidad_verificada")
    @Builder.Default
    private Boolean identidadVerificada = false;

    @Column(name = "ruta_carnet_anverso", length = 255)
    private String rutaCarnetAnverso;

    @Column(name = "ruta_carnet_reverso", length = 255)
    private String rutaCarnetReverso;

    // --- Campos de perfil del postulante ---

    @Enumerated(EnumType.STRING)
    @Column(name = "genero", length = 25)
    private Genero genero;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "autoidentificacion_etnica", length = 100)
    private String autoidentificacionEtnica;

    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_educativo", length = 30)
    private NivelEducativo nivelEducativo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ciudad")
    private Ciudad ciudad;

    @Column(name = "telefono", length = 25)
    private String telefono;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_civil", length = 20)
    private EstadoCivil estadoCivil;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ciudad_nacimiento")
    private Ciudad ciudadNacimiento;

    @Column(name = "provincia_nacimiento", length = 100)
    private String provinciaNacimiento;

    @Column(name = "direccion_domicilio", length = 255)
    private String direccionDomicilio;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "usuario_carrera", joinColumns = @JoinColumn(name = "id_usuario"))
    @Column(name = "carrera", length = 150)
    @Builder.Default
    private List<String> carreras = new ArrayList<>();

    // Solo tiene efecto cuando rol == EVALUADOR (ver
    // UsuarioServiceImpl.permisosEfectivos): un conjunto vacío no significa
    // "sin permisos", sino "usar los valores por defecto", así que una
    // cuenta EVALUADOR creada antes de que existiera esta tabla sigue
    // funcionando igual que antes sin necesitar ninguna migración de datos.
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "usuario_permiso", joinColumns = @JoinColumn(name = "id_usuario"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permiso", length = 40)
    @Builder.Default
    private Set<Permiso> permisos = new HashSet<>();

    // Solo tiene efecto cuando rol == EVALUADOR: un conjunto vacío significa
    // "sin restricción" (ve todos los programas, el comportamiento de
    // siempre), así que un evaluador existente no se ve afectado hasta que
    // un admin le asigne programas puntuales (ver AccesoProgramaService).
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "usuario_programa_asignado", joinColumns = @JoinColumn(name = "id_usuario"))
    @Column(name = "id_programa")
    @Builder.Default
    private Set<Long> programasAsignados = new HashSet<>();

    /**
     * Nombre completo derivado (no persistido) para mostrar en listados y
     * reportes sin duplicar el dato en la base.
     */
    public String getNombreCompleto() {
        StringBuilder sb = new StringBuilder();
        if (nombre != null && !nombre.isBlank()) sb.append(nombre);
        if (apellidoPaterno != null && !apellidoPaterno.isBlank()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(apellidoPaterno);
        }
        if (apellidoMaterno != null && !apellidoMaterno.isBlank()) {
            if (sb.length() > 0) sb.append(' ');
            sb.append(apellidoMaterno);
        }
        return sb.toString();
    }
}
