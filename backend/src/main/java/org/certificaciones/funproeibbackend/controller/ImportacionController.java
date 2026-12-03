package org.certificaciones.funproeibbackend.controller;

import org.certificaciones.funproeibbackend.dto.ActualizarAprovechamientoItem;
import org.certificaciones.funproeibbackend.dto.ImportarPostulanteRequest;
import org.certificaciones.funproeibbackend.dto.ImportarProgramaRequest;
import org.certificaciones.funproeibbackend.service.ImportacionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/importacion")
@RequiredArgsConstructor
public class ImportacionController {

    private final ImportacionService importacionService;

    @PostMapping("/programas")
    public ResponseEntity<Map<String, Long>> crearProgramaHistorico(@Valid @RequestBody ImportarProgramaRequest request) {
        Long id = importacionService.crearProgramaHistorico(request);
        return ResponseEntity.ok(Map.of("idPrograma", id));
    }

    @PostMapping("/postulantes")
    public ResponseEntity<Map<String, Integer>> importarPostulantes(@Valid @RequestBody List<ImportarPostulanteRequest> items) {
        int importados = importacionService.importarPostulantes(items);
        return ResponseEntity.ok(Map.of("importados", importados));
    }

    @PatchMapping("/aprovechamiento")
    public ResponseEntity<Map<String, Integer>> actualizarAprovechamiento(@Valid @RequestBody List<ActualizarAprovechamientoItem> items) {
        int actualizados = importacionService.actualizarAprovechamiento(items);
        return ResponseEntity.ok(Map.of("actualizados", actualizados));
    }
}
