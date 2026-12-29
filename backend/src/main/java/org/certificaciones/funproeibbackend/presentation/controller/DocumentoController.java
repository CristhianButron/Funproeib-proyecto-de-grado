package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.ExpedienteResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.ObservarDocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.usecase.DocumentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

// Los documentos cuelgan de una postulación: la autorización por dueño resuelve de quién es vía RecursoAuthService/@recursoAuth.
@RestController
@RequestMapping("/api/documentos")
@RequiredArgsConstructor
public class DocumentoController {

    private final DocumentoService documentoService;

    // En la práctica lo usa el propio postulante (dueño); el permiso de evaluador es defensivo.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_EDITAR') or @recursoAuth.esDuenoDePostulacion(#request.idPostulacion, authentication.name)")
    @PostMapping
    public ResponseEntity<DocumentoResponse> registrar(@Valid @RequestBody DocumentoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(documentoService.registrar(request));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_EDITAR') or @recursoAuth.esDuenoDePostulacion(#idPostulacion, authentication.name)")
    @PostMapping(value = "/subir", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentoResponse> subir(
            @RequestParam Long idPostulacion,
            @RequestParam Long idReqDocumento,
            @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentoService.subirArchivo(idPostulacion, idReqDocumento, ArchivoWebMapper.aArchivoSubido(archivo)));
    }

    // Descargar el archivo: lo usan las fichas de Postulantes y Beneficiarios.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER') or @recursoAuth.esDuenoDeDocumento(#id, authentication.name)")
    @GetMapping("/{id}/archivo")
    public ResponseEntity<Resource> descargar(@PathVariable Long id) {
        return ArchivoWebMapper.aRespuesta(documentoService.descargar(id));
    }

    // Lo usan Postulantes, Beneficiarios y Evaluaciones (para saber si ya están todos verificados antes de calificar).
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER','PERM_EVALUACIONES_VER') or @recursoAuth.esDuenoDePostulacion(#idPostulacion, authentication.name)")
    @GetMapping("/postulacion/{idPostulacion}")
    public ResponseEntity<List<DocumentoResponse>> listarPorPostulacion(@PathVariable Long idPostulacion) {
        return ResponseEntity.ok(documentoService.listarPorPostulacion(idPostulacion));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER') or @recursoAuth.esDuenoDeDocumento(#id, authentication.name)")
    @GetMapping("/{id}/versiones/{numero}/archivo")
    public ResponseEntity<Resource> descargarVersion(@PathVariable Long id, @PathVariable int numero) {
        return ArchivoWebMapper.aRespuesta(documentoService.descargarVersion(id, numero));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER')")
    @GetMapping("/expediente/{idUsuario}")
    public ResponseEntity<ExpedienteResponse> expediente(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(documentoService.obtenerExpediente(idUsuario));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_EDITAR')")
    @PatchMapping("/{id}/aprobar")
    public ResponseEntity<DocumentoResponse> aprobar(@PathVariable Long id) {
        return ResponseEntity.ok(documentoService.aprobar(id));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_EDITAR')")
    @PatchMapping("/{id}/observar")
    public ResponseEntity<DocumentoResponse> observar(@PathVariable Long id, @RequestBody ObservarDocumentoRequest request) {
        return ResponseEntity.ok(documentoService.observar(id, request.getMotivo()));
    }

    // Solo el dueño, y solo una primera entrega sin revisar: ni siquiera un ADMIN puede borrar el historial.
    @PreAuthorize("@recursoAuth.esDuenoDeDocumento(#id, authentication.name)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        documentoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
