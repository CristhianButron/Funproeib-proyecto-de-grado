package org.certificaciones.funproeibbackend.controller;

import org.certificaciones.funproeibbackend.dto.ProgramaRequest;
import org.certificaciones.funproeibbackend.dto.ProgramaResponse;
import org.certificaciones.funproeibbackend.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.service.ProgramaService;
import org.certificaciones.funproeibbackend.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/programas")
@RequiredArgsConstructor
public class ProgramaController {

    private final ProgramaService programaService;
    private final UsuarioService usuarioService;

    @PostMapping
    public ResponseEntity<ProgramaResponse> crear(@Valid @RequestBody ProgramaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programaService.crear(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgramaResponse> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(programaService.obtenerPorId(id));
    }

    @GetMapping
    public ResponseEntity<List<ProgramaResponse>> listarTodos() {
        return ResponseEntity.ok(programaService.listarTodos());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProgramaResponse> actualizar(@PathVariable Long id, @Valid @RequestBody ProgramaRequest request) {
        return ResponseEntity.ok(programaService.actualizar(id, request));
    }

    // Sin esto, cualquier usuario autenticado (incluido un postulante) podía
    // abrir o cerrar un programa. Un evaluador con PERM_PROGRAMAS_EDITAR
    // también puede (ver SecurityConfig).
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROGRAMAS_EDITAR')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<ProgramaResponse> cambiarEstado(@PathVariable Long id, @RequestParam String estado) {
        return ResponseEntity.ok(programaService.cambiarEstado(id, estado));
    }

    // Quién puede ver/calificar este programa (ver AccesoProgramaService):
    // a propósito ADMIN-only (ver SecurityConfig), distinto de
    // PERM_PROGRAMAS_EDITAR, porque decidir quién tiene acceso a qué es una
    // acción de administración de personas, no de contenido del programa.
    @GetMapping("/{id}/evaluadores-asignados")
    public ResponseEntity<List<UsuarioResponse>> evaluadoresAsignados(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.evaluadoresAsignadosDePrograma(id));
    }

    @PatchMapping("/{id}/evaluadores-asignados")
    public ResponseEntity<Void> actualizarEvaluadoresAsignados(@PathVariable Long id, @RequestParam(required = false) Set<Long> evaluadores) {
        usuarioService.actualizarEvaluadoresDePrograma(id, evaluadores);
        return ResponseEntity.noContent().build();
    }
}
