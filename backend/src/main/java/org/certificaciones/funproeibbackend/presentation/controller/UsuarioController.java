package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.AdminCambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CambiarPasswordObligatorioRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CambiarPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.LecturaCarnetResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.LoginRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.MedicionRevision;
import org.certificaciones.funproeibbackend.application.usuarios.dto.OlvidePasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.ReenviarVerificacionRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.RestablecerPasswordRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioActualizarRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioCrearRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioEditarBasicoRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioRegistroRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.AutenticacionService;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.ContrasenaService;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.IdentidadService;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.LecturaCarnetService;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.RegistroCuentaService;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.UsuarioService;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final RegistroCuentaService registroService;
    private final AutenticacionService autenticacionService;
    private final ContrasenaService contrasenaService;
    private final IdentidadService identidadService;
    private final LecturaCarnetService lecturaCarnetService;

    @PostMapping(value = "/registro", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UsuarioResponse> registrar(
            @Valid @RequestPart("datos") UsuarioRegistroRequest request,
            @RequestPart("carnetAnverso") MultipartFile carnetAnverso,
            @RequestPart("carnetReverso") MultipartFile carnetReverso) {
        return ResponseEntity.status(HttpStatus.CREATED).body(registroService.registrar(request,
                ArchivoWebMapper.aArchivoSubido(carnetAnverso), ArchivoWebMapper.aArchivoSubido(carnetReverso)));
    }

    @PostMapping("/login")
    public ResponseEntity<UsuarioResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(autenticacionService.login(request));
    }

    // Cualquiera ve su propio perfil; admin o evaluador con permiso de Postulantes/Beneficiarios ve el de cualquiera.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER') or #id.toString() == authentication.name")
    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerPorId(id));
    }

    @PreAuthorize("hasRole('ADMIN') or #id.toString() == authentication.name")
    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> actualizarPerfil(@PathVariable Long id, @Valid @RequestBody UsuarioActualizarRequest request) {
        return ResponseEntity.ok(usuarioService.actualizarPerfil(id, request));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/datos-basicos")
    public ResponseEntity<UsuarioResponse> editarDatosBasicos(@PathVariable Long id, @Valid @RequestBody UsuarioEditarBasicoRequest request) {
        return ResponseEntity.ok(usuarioService.editarDatosBasicos(id, request));
    }

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarTodos() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    // Distinto de listarTodos(): esta filtra/pagina en la BD; listarTodos() sigue porque ListaNegraComponent necesita la lista completa.
    @GetMapping("/pagina")
    public ResponseEntity<PageResponse<UsuarioResponse>> listarPaginado(
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) RolUsuario rol) {
        return ResponseEntity.ok(usuarioService.listarPaginado(pagina, tamano, busqueda, rol));
    }

    // Distinto de /registro: un ADMIN crea directamente cuentas de staff sin pasar por la verificación de carnet.
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<UsuarioResponse> crear(@Valid @RequestBody UsuarioCrearRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(request));
    }

    @GetMapping("/pendientes-identidad")
    public ResponseEntity<List<UsuarioResponse>> listarPendientesIdentidad() {
        return ResponseEntity.ok(identidadService.listarPendientesIdentidad());
    }

    @GetMapping("/verificar-correo")
    public ResponseEntity<Void> verificarCorreo(@RequestParam String token) {
        registroService.verificarCorreo(token);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/reenviar-verificacion")
    public ResponseEntity<Void> reenviarVerificacion(@Valid @RequestBody ReenviarVerificacionRequest request) {
        registroService.reenviarVerificacion(request.getCorreo());
        return ResponseEntity.noContent().build();
    }

    // Siempre responde 204, exista o no la cuenta: revelarlo permitiría averiguar qué correos están registrados.
    @PostMapping("/olvide-password")
    public ResponseEntity<Void> olvidePassword(@Valid @RequestBody OlvidePasswordRequest request) {
        contrasenaService.solicitarRecuperacionPassword(request.getCorreo());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/restablecer-password")
    public ResponseEntity<Void> restablecerPassword(@Valid @RequestBody RestablecerPasswordRequest request) {
        contrasenaService.restablecerPassword(request);
        return ResponseEntity.noContent().build();
    }

    // Solo uno mismo: ni el admin puede usar esto para cambiarle la contraseña a otro (exige la actual).
    @PreAuthorize("#request.idUsuario.toString() == authentication.name")
    @PostMapping("/cambiar-password")
    public ResponseEntity<Void> cambiarPassword(@Valid @RequestBody CambiarPasswordRequest request) {
        contrasenaService.cambiarPassword(request);
        return ResponseEntity.noContent().build();
    }

    // Sin contraseña actual, solo para el cambio obligatorio del primer ingreso (el servidor exige debeCambiarPassword=true).
    @PreAuthorize("#request.idUsuario.toString() == authentication.name")
    @PostMapping("/cambiar-password-obligatorio")
    public ResponseEntity<Void> cambiarPasswordObligatorio(@Valid @RequestBody CambiarPasswordObligatorioRequest request) {
        contrasenaService.cambiarPasswordObligatorio(request);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/rol")
    public ResponseEntity<UsuarioResponse> cambiarRol(@PathVariable Long id, @RequestParam RolUsuario rol) {
        return ResponseEntity.ok(usuarioService.cambiarRol(id, rol));
    }

    @PatchMapping("/{id}/activo")
    public ResponseEntity<UsuarioResponse> cambiarActivo(@PathVariable Long id, @RequestParam boolean activo) {
        return ResponseEntity.ok(usuarioService.cambiarActivo(id, activo));
    }

    // Para cuando EVALUADOR/POSTULANTE olvidó su contraseña y no puede usar /olvide-password; el servicio rechaza cuentas ADMIN.
    @PatchMapping("/{id}/contrasena")
    public ResponseEntity<Void> cambiarPasswordAdmin(@PathVariable Long id, @Valid @RequestBody AdminCambiarPasswordRequest request) {
        contrasenaService.cambiarPasswordAdmin(id, request);
        return ResponseEntity.noContent().build();
    }

    // Solo tiene efecto si el usuario es EVALUADOR: el admin le otorga solo las secciones que necesita.
    @PatchMapping("/{id}/permisos")
    public ResponseEntity<UsuarioResponse> actualizarPermisos(@PathVariable Long id, @RequestParam(required = false) Set<Permiso> permisos) {
        return ResponseEntity.ok(usuarioService.actualizarPermisos(id, permisos));
    }

    @GetMapping("/{id}/carnet/anverso")
    public ResponseEntity<Resource> carnetAnverso(@PathVariable Long id) {
        return ArchivoWebMapper.aRespuesta(identidadService.obtenerCarnet(id, true));
    }

    @GetMapping("/{id}/carnet/reverso")
    public ResponseEntity<Resource> carnetReverso(@PathVariable Long id) {
        return ArchivoWebMapper.aRespuesta(identidadService.obtenerCarnet(id, false));
    }

    // Lo que se leyó del carnet comparado con lo declarado: ayuda a revisar, no decide.
    @GetMapping("/{id}/carnet/lectura")
    public ResponseEntity<LecturaCarnetResponse> lecturaCarnet(@PathVariable Long id) {
        return ResponseEntity.ok(lecturaCarnetService.obtener(id));
    }

    @PostMapping("/{id}/carnet/lectura")
    public ResponseEntity<LecturaCarnetResponse> volverALeerCarnet(@PathVariable Long id) {
        return ResponseEntity.accepted().body(lecturaCarnetService.volverALeer(id));
    }

    // segundos y conOcr: cuánto tardó la revisión y si la lectura estaba a la vista (ver TiempoRevision).
    @PatchMapping("/{id}/identidad/verificar")
    public ResponseEntity<UsuarioResponse> verificarIdentidad(@PathVariable Long id, @RequestParam(required = false) Integer segundos,
                                                              @RequestParam(defaultValue = "false") boolean conOcr) {
        return ResponseEntity.ok(identidadService.verificarIdentidad(id, new MedicionRevision(segundos, conOcr)));
    }

    // Elimina la cuenta completa del postulante: no hay nada que devolver, ya no existe.
    @PatchMapping("/{id}/identidad/rechazar")
    public ResponseEntity<Void> rechazarIdentidad(@PathVariable Long id, @RequestParam(required = false) Integer segundos,
                                                  @RequestParam(defaultValue = "false") boolean conOcr) {
        identidadService.rechazarIdentidad(id, new MedicionRevision(segundos, conOcr));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
