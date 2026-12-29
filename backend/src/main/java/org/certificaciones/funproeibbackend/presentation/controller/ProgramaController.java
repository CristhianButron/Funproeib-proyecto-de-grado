package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.programas.dto.NuevaEdicionRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ProgramaRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ProgramaResponse;
import org.certificaciones.funproeibbackend.application.programas.usecase.ProgramaService;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.UsuarioService;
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

    @PostMapping("/{id}/nueva-edicion")
    public ResponseEntity<ProgramaResponse> crearNuevaEdicion(@PathVariable Long id, @Valid @RequestBody NuevaEdicionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programaService.crearNuevaEdicion(id, request));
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

    // Sin esto, cualquier autenticado (incluido postulante) podía abrir/cerrar un programa.
    @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_PROGRAMAS_EDITAR')")
    @PatchMapping("/{id}/estado")
    public ResponseEntity<ProgramaResponse> cambiarEstado(@PathVariable Long id, @RequestParam String estado) {
        return ResponseEntity.ok(programaService.cambiarEstado(id, estado));
    }

    // ADMIN-only a propósito (ver SecurityConfig), distinto de PERM_PROGRAMAS_EDITAR: es administración de personas, no de contenido.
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
