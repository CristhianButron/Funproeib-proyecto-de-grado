package org.certificaciones.funproeibbackend.presentation.controller;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.correos.dto.CorreoResponse;
import org.certificaciones.funproeibbackend.application.correos.usecase.CorreoService;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

// Solo administrador (ver SecurityConfig).
@RestController
@RequestMapping("/api/correos")
@RequiredArgsConstructor
public class CorreoController {

    private final CorreoService correoService;

    @GetMapping
    public ResponseEntity<PageResponse<CorreoResponse>> listar(
            @RequestParam(required = false) EstadoCorreo estado,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano) {
        return ResponseEntity.ok(correoService.listar(estado, pagina, tamano));
    }

    @GetMapping("/resumen")
    public ResponseEntity<Map<EstadoCorreo, Long>> resumen() {
        return ResponseEntity.ok(correoService.resumen());
    }

    @PostMapping("/{id}/reintentar")
    public ResponseEntity<CorreoResponse> reintentar(@PathVariable Long id) {
        return ResponseEntity.ok(correoService.reintentar(id));
    }
}
