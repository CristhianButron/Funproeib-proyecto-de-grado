package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaRequest;
import org.certificaciones.funproeibbackend.application.postulaciones.dto.RespuestaResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.RespuestaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// Las respuestas cuelgan de una postulación: la autorización por dueño resuelve de quién es vía RecursoAuthService/@recursoAuth.
@RestController
@RequestMapping("/api/respuestas")
@RequiredArgsConstructor
public class RespuestaController {

    private final RespuestaService respuestaService;

    @PreAuthorize("hasRole('ADMIN') or @recursoAuth.esDuenoDePostulacion(#request.idPostulacion, authentication.name)")
    @PostMapping
    public ResponseEntity<RespuestaResponse> guardar(@Valid @RequestBody RespuestaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(respuestaService.guardar(request));
    }

    // Lo usa Evaluaciones, para leer las respuestas antes de calificar.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_EVALUACIONES_VER') or @recursoAuth.esDuenoDePostulacion(#idPostulacion, authentication.name)")
    @GetMapping("/postulacion/{idPostulacion}")
    public ResponseEntity<List<RespuestaResponse>> listarPorPostulacion(@PathVariable Long idPostulacion) {
        return ResponseEntity.ok(respuestaService.listarPorPostulacion(idPostulacion));
    }

    @PreAuthorize("hasRole('ADMIN') or @recursoAuth.esDuenoDeRespuesta(#id, authentication.name)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        respuestaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
