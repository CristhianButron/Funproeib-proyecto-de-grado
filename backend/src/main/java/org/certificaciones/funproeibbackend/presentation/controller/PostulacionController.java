package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.postulaciones.dto.HistorialEstadoResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.PostulacionResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionService;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoAprovechamiento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/postulaciones")
@RequiredArgsConstructor
public class PostulacionController {

    private final PostulacionService postulacionService;

    // Uno mismo postula por sí mismo; un admin también puede crearla a nombre de otro (carga manual).
    @PreAuthorize("hasRole('ADMIN') or #request.idUsuario.toString() == authentication.name")
    @PostMapping
    public ResponseEntity<PostulacionResponse> crear(@Valid @RequestBody PostulacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(postulacionService.crear(request));
    }

    // Sin esto, cualquier postulante podía ver la postulación de otro cambiando el id en la URL.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER') or @recursoAuth.esDuenoDePostulacion(#id, authentication.name)")
    @GetMapping("/{id}")
    public ResponseEntity<PostulacionResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(postulacionService.obtenerPorId(id));
    }

    @GetMapping("/programa/{idPrograma}")
    public ResponseEntity<List<PostulacionResponse>> listarPorPrograma(@PathVariable Long idPrograma) {
        return ResponseEntity.ok(postulacionService.listarPorPrograma(idPrograma));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER') or #idUsuario.toString() == authentication.name")
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<PostulacionResponse>> listarPorUsuario(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(postulacionService.listarPorUsuario(idUsuario));
    }

    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<PostulacionResponse>> listarPorEstado(@PathVariable EstadoPostulacion estado) {
        return ResponseEntity.ok(postulacionService.listarPorEstado(estado));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<PostulacionResponse> cambiarEstado(
            @PathVariable Long id,
            @RequestParam EstadoPostulacion estado,
            @RequestParam(required = false) String motivo) {
        return ResponseEntity.ok(postulacionService.cambiarEstado(id, estado, motivo));
    }

    // Quién cambió cada estado, cuándo y por qué: información interna, no se expone al postulante.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_EVALUACIONES_VER')")
    @GetMapping("/{id}/historial")
    public ResponseEntity<List<HistorialEstadoResponse>> historial(@PathVariable Long id) {
        return ResponseEntity.ok(postulacionService.listarHistorial(id));
    }

    @PatchMapping("/{id}/aprovechamiento")
    public ResponseEntity<PostulacionResponse> registrarAprovechamiento(
            @PathVariable Long id,
            @RequestParam EstadoAprovechamiento estado) {
        return ResponseEntity.ok(postulacionService.registrarAprovechamiento(id, estado));
    }
}
