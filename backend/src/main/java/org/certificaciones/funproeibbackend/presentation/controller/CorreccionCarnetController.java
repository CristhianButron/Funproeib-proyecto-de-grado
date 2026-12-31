package org.certificaciones.funproeibbackend.presentation.controller;

import lombok.RequiredArgsConstructor;
import org.certificaciones.funproeibbackend.application.usuarios.dto.CorreccionPendienteResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.PedirCorreccionRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.CorreccionCarnetService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class CorreccionCarnetController {

    private final CorreccionCarnetService correccionService;

    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/identidad/correccion")
    public ResponseEntity<UsuarioResponse> pedir(@PathVariable Long id, @RequestBody PedirCorreccionRequest request) {
        return ResponseEntity.ok(correccionService.pedir(id, request));
    }

    // Las dos siguientes son públicas: quien las usa todavía no puede iniciar sesión, lo identifica el enlace de su correo.
    @GetMapping("/corregir-carnet")
    public ResponseEntity<CorreccionPendienteResponse> consultar(@RequestParam String token) {
        return ResponseEntity.ok(correccionService.consultar(token));
    }

    @PostMapping(value = "/corregir-carnet", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> entregar(@RequestParam String token, @RequestPart("carnetAnverso") MultipartFile carnetAnverso,
                                         @RequestPart("carnetReverso") MultipartFile carnetReverso) {
        correccionService.entregar(token, ArchivoWebMapper.aArchivoSubido(carnetAnverso), ArchivoWebMapper.aArchivoSubido(carnetReverso));
        return ResponseEntity.noContent().build();
    }
}
