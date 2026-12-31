package org.certificaciones.funproeibbackend.presentation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.AvanceModuloRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.MiProgramaResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.ParticipacionResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.SeguimientoResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.SeguimientoService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Seguimiento administrativo por módulo: información interna. El postulante solo tiene /mis-programas, sin notas ni evidencias.
@RestController
@RequestMapping("/api/seguimiento")
@RequiredArgsConstructor
@PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_BENEFICIARIOS_VER')")
public class SeguimientoController {

    private final SeguimientoService seguimientoService;

    @GetMapping("/postulacion/{idPostulacion}")
    public ResponseEntity<SeguimientoResponse> obtener(@PathVariable Long idPostulacion) {
        return ResponseEntity.ok(seguimientoService.obtener(idPostulacion));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_BENEFICIARIOS_EDITAR')")
    @PutMapping("/postulacion/{idPostulacion}/modulo/{idModulo}")
    public ResponseEntity<SeguimientoResponse> registrar(@PathVariable Long idPostulacion, @PathVariable Long idModulo,
                                                         @Valid @RequestBody AvanceModuloRequest request) {
        return ResponseEntity.ok(seguimientoService.registrar(idPostulacion, idModulo, request));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/mis-programas")
    public ResponseEntity<List<MiProgramaResponse>> misProgramas() {
        return ResponseEntity.ok(seguimientoService.listarMios());
    }

    @GetMapping("/programa/{idPrograma}")
    public ResponseEntity<List<ParticipacionResponse>> listarPorPrograma(@PathVariable Long idPrograma) {
        return ResponseEntity.ok(seguimientoService.listarPorPrograma(idPrograma));
    }

    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<ParticipacionResponse>> listarPorUsuario(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(seguimientoService.listarPorUsuario(idUsuario));
    }
}
