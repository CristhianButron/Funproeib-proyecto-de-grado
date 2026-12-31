package org.certificaciones.funproeibbackend.presentation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.reportes.dto.ConfiguracionReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.OpcionesReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteGuardadoRequest;
import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteGuardadoResponse;
import org.certificaciones.funproeibbackend.application.reportes.dto.TablaReporte;
import org.certificaciones.funproeibbackend.application.reportes.usecase.ReporteGuardadoService;
import org.certificaciones.funproeibbackend.application.reportes.usecase.ReporteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Administrador o quien tenga REPORTES_VER (ver SecurityConfig).
@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteService reporteService;
    private final ReporteGuardadoService guardados;

    @GetMapping("/opciones")
    public ResponseEntity<OpcionesReporte> opciones() {
        return ResponseEntity.ok(reporteService.opciones());
    }

    @PostMapping("/generar")
    public ResponseEntity<TablaReporte> generar(@RequestBody ConfiguracionReporte configuracion) {
        return ResponseEntity.ok(reporteService.generar(configuracion));
    }

    @GetMapping("/guardados")
    public ResponseEntity<List<ReporteGuardadoResponse>> listarGuardados() {
        return ResponseEntity.ok(guardados.listar());
    }

    @PostMapping("/guardados")
    public ResponseEntity<ReporteGuardadoResponse> guardar(@Valid @RequestBody ReporteGuardadoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(guardados.crear(request));
    }

    @PutMapping("/guardados/{id}")
    public ResponseEntity<ReporteGuardadoResponse> actualizar(@PathVariable Long id, @Valid @RequestBody ReporteGuardadoRequest request) {
        return ResponseEntity.ok(guardados.actualizar(id, request));
    }

    @DeleteMapping("/guardados/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        guardados.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
