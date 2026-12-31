package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCivil;
import org.certificaciones.funproeibbackend.domain.model.enums.Genero;
import org.certificaciones.funproeibbackend.domain.model.enums.NivelEducativo;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario {

    private static final int DIAS_PARA_CORREGIR = 7;
    private static final int MOTIVO_MAXIMO = 500;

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

    // --- Bloqueo temporal por intentos fallidos de login (ver UsuarioServiceImpl.login) ---

    // Nullable: cuentas creadas antes de este cambio quedan en NULL; login() trata null como 0.
    @Column(name = "intentos_fallidos")
    private Integer intentosFallidos;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    // --- Recuperación de contraseña olvidada ---

    @Column(name = "token_recuperacion", length = 100)
    private String tokenRecuperacion;

    @Column(name = "token_recuperacion_expira")
    private LocalDateTime tokenRecuperacionExpira;

    // --- Verificación de identidad (carnet): hasta que un Administrador la verifique, la cuenta no puede iniciar sesión ---

    @Column(name = "identidad_verificada")
    @Builder.Default
    private Boolean identidadVerificada = false;

    // La habilitó la lectura del carnet porque todo coincidía; ninguna persona la revisó todavía.
    @Column(name = "verificada_automaticamente", nullable = false, columnDefinition = "boolean not null default false")
    @Builder.Default
    private Boolean verificadaAutomaticamente = false;

    // Alguien deshizo una verificación automática: aunque las fotos nuevas coincidan, decide una persona.
    @Column(name = "exige_revision_manual", nullable = false, columnDefinition = "boolean not null default false")
    @Builder.Default
    private Boolean exigeRevisionManual = false;

    @Column(name = "ruta_carnet_anverso", length = 255)
    private String rutaCarnetAnverso;

    @Column(name = "ruta_carnet_reverso", length = 255)
    private String rutaCarnetReverso;

    // --- Corrección pedida al revisar el carnet. Con motivo = se espera que la persona suba fotos nuevas ---

    @Column(name = "motivo_correccion", length = MOTIVO_MAXIMO)
    private String motivoCorreccion;

    @Column(name = "token_correccion", length = 100)
    private String tokenCorreccion;

    @Column(name = "token_correccion_expira")
    private LocalDateTime tokenCorreccionExpira;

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

    // Solo aplica a rol == EVALUADOR; vacío significa "usar los valores por defecto" (ver UsuarioServiceImpl.permisosEfectivos).
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "usuario_permiso", joinColumns = @JoinColumn(name = "id_usuario"))
    @Enumerated(EnumType.STRING)
    @Column(name = "permiso", length = 40)
    @Builder.Default
    private Set<Permiso> permisos = new HashSet<>();

    // Solo aplica a rol == EVALUADOR; vacío significa "sin restricción", ve todos los programas (ver AccesoProgramaService).
    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "usuario_programa_asignado", joinColumns = @JoinColumn(name = "id_usuario"))
    @Column(name = "id_programa")
    @Builder.Default
    private Set<Long> programasAsignados = new HashSet<>();

    /** La decisión de una persona, que también confirma una verificación automática. */
    public void verificarIdentidad() {
        identidadVerificada = true;
        verificadaAutomaticamente = false;
        exigeRevisionManual = false;
        cerrarCorreccion();
    }

    /** Falso si no corresponde: ya estaba verificada, se le pidió corregir las fotos o una persona debe revisarla. */
    public boolean verificarAutomaticamente() {
        if (Boolean.TRUE.equals(identidadVerificada) || exigeRevisionManual || motivoCorreccion != null) {
            return false;
        }
        identidadVerificada = true;
        verificadaAutomaticamente = true;
        return true;
    }

    /**
     * Pide fotos nuevas del carnet. Repetirlo cambia el enlace: el anterior deja de servir.
     * Una verificación automática se puede deshacer así; la que hizo una persona, no.
     */
    public void pedirCorreccion(String motivo, LocalDateTime ahora) {
        if (Boolean.TRUE.equals(identidadVerificada) && !verificadaAutomaticamente) {
            throw new BusinessException("La identidad de esta cuenta ya fue verificada");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new BusinessException("Debes escribir qué tiene que corregir la persona");
        }
        if (motivo.strip().length() > MOTIVO_MAXIMO) {
            throw new BusinessException("El motivo no puede superar los " + MOTIVO_MAXIMO + " caracteres");
        }
        if (verificadaAutomaticamente) {
            identidadVerificada = false;
            verificadaAutomaticamente = false;
            exigeRevisionManual = true;
        }
        motivoCorreccion = motivo.strip();
        tokenCorreccion = UUID.randomUUID().toString();
        tokenCorreccionExpira = ahora.plusDays(DIAS_PARA_CORREGIR);
    }

    public boolean puedeCorregir(LocalDateTime ahora) {
        return tokenCorreccionExpira != null && ahora.isBefore(tokenCorreccionExpira);
    }

    public void cerrarCorreccion() {
        motivoCorreccion = null;
        tokenCorreccion = null;
        tokenCorreccionExpira = null;
    }

    // Nombre completo derivado (no persistido), para listados y reportes.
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
