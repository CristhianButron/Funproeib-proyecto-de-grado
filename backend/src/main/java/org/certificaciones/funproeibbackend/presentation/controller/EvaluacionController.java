package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionRequest;
import org.certificaciones.funproeibbackend.application.evaluaciones.dto.EvaluacionResponse;
import org.certificaciones.funproeibbackend.application.evaluaciones.usecase.EvaluacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/evaluaciones")
@RequiredArgsConstructor
public class EvaluacionController {

    private final EvaluacionService evaluacionService;

    @PostMapping
    public ResponseEntity<EvaluacionResponse> evaluar(@Valid @RequestBody EvaluacionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(evaluacionService.evaluar(request));
    }

    @GetMapping("/postulacion/{idPostulacion}")
    public ResponseEntity<EvaluacionResponse> obtenerPorPostulacion(@PathVariable Long idPostulacion) {
        return ResponseEntity.ok(evaluacionService.obtenerPorPostulacion(idPostulacion));
    }

    // Corrige una evaluación ya guardada: a diferencia de POST, no exige que la postulación esté PENDIENTE.
    @PutMapping("/postulacion/{idPostulacion}")
    public ResponseEntity<EvaluacionResponse> actualizar(@PathVariable Long idPostulacion, @Valid @RequestBody EvaluacionRequest request) {
        return ResponseEntity.ok(evaluacionService.actualizar(idPostulacion, request));
    }
}
