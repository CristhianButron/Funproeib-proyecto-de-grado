package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ReqDocumentoResponse;
import org.certificaciones.funproeibbackend.application.programas.usecase.ReqDocumentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/req-documentos")
@RequiredArgsConstructor
public class ReqDocumentoController {

    private final ReqDocumentoService reqDocumentoService;

    @PostMapping
    public ResponseEntity<ReqDocumentoResponse> crear(@Valid @RequestBody ReqDocumentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reqDocumentoService.crear(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReqDocumentoResponse> actualizar(@PathVariable Long id, @Valid @RequestBody ReqDocumentoRequest request) {
        return ResponseEntity.ok(reqDocumentoService.actualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        reqDocumentoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/programa/{idPrograma}")
    public ResponseEntity<List<ReqDocumentoResponse>> listarPorPrograma(@PathVariable Long idPrograma) {
        return ResponseEntity.ok(reqDocumentoService.listarPorPrograma(idPrograma));
    }
}
