package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.comun.dto.PageResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.AccesoDocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.BuscarDocumentosRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DatosDocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoEncontradoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.ExpedienteResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.ObservarDocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.usecase.BusquedaDocumentosService;
import org.certificaciones.funproeibbackend.application.documentos.usecase.DocumentoService;
import org.certificaciones.funproeibbackend.domain.model.enums.AccionDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.CategoriaDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

// Los documentos cuelgan de una postulación: la autorización por dueño resuelve de quién es vía RecursoAuthService/@recursoAuth.
@RestController
@RequestMapping("/api/documentos")
@RequiredArgsConstructor
public class DocumentoController {

    private final DocumentoService documentoService;
    private final BusquedaDocumentosService busquedaService;

    // Los programas que puede ver un evaluador los limita el service, dentro de la consulta.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER')")
    @GetMapping("/buscar")
    public ResponseEntity<PageResponse<DocumentoEncontradoResponse>> buscar(
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Long idPrograma,
            @RequestParam(required = false) CategoriaDocumento categoria,
            @RequestParam(required = false) TipoDocumento formato,
            @RequestParam(required = false) EstadoDocumento estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamano) {
        return ResponseEntity.ok(busquedaService.buscar(
                new BuscarDocumentosRequest(texto, idPrograma, categoria, formato, estado, fechaDesde, fechaHasta), pagina, tamano));
    }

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
            @RequestParam(required = false) String emisor,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEmision,
            @RequestParam("archivo") MultipartFile archivo) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentoService.subirArchivo(idPostulacion, idReqDocumento, ArchivoWebMapper.aArchivoSubido(archivo),
                        new DatosDocumentoRequest(emisor, fechaEmision)));
    }

    // Descargar el archivo: lo usan las fichas de Postulantes y Beneficiarios.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER') or @recursoAuth.esDuenoDeDocumento(#id, authentication.name)")
    @GetMapping("/{id}/archivo")
    public ResponseEntity<Resource> descargar(@PathVariable Long id, @RequestParam(defaultValue = "CONSULTA") AccionDocumento accion) {
        return ArchivoWebMapper.aRespuesta(documentoService.descargar(id, accion));
    }

    // Lo usan Postulantes, Beneficiarios y Evaluaciones (para saber si ya están todos aprobados antes de calificar).
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER','PERM_EVALUACIONES_VER') or @recursoAuth.esDuenoDePostulacion(#idPostulacion, authentication.name)")
    @GetMapping("/postulacion/{idPostulacion}")
    public ResponseEntity<List<DocumentoResponse>> listarPorPostulacion(@PathVariable Long idPostulacion) {
        return ResponseEntity.ok(documentoService.listarPorPostulacion(idPostulacion));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER') or @recursoAuth.esDuenoDeDocumento(#id, authentication.name)")
    @GetMapping("/{id}/versiones/{numero}/archivo")
    public ResponseEntity<Resource> descargarVersion(@PathVariable Long id, @PathVariable int numero,
                                                     @RequestParam(defaultValue = "CONSULTA") AccionDocumento accion) {
        return ArchivoWebMapper.aRespuesta(documentoService.descargarVersion(id, numero, accion));
    }

    // Solo para enlaces; los archivos se registran al pedirlos.
    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_VER','PERM_BENEFICIARIOS_VER') or @recursoAuth.esDuenoDeDocumento(#id, authentication.name)")
    @PostMapping("/{id}/consulta")
    public ResponseEntity<Void> registrarConsulta(@PathVariable Long id, @RequestParam(required = false) Integer version) {
        documentoService.registrarConsultaDeEnlace(id, version);
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}/accesos")
    public ResponseEntity<List<AccesoDocumentoResponse>> accesos(@PathVariable Long id) {
        return ResponseEntity.ok(documentoService.listarAccesos(id));
    }

    @PreAuthorize("hasAnyAuthority('ROLE_ADMIN','PERM_POSTULANTES_EDITAR')")
    @PatchMapping("/{id}/datos")
    public ResponseEntity<DocumentoResponse> actualizarDatos(@PathVariable Long id, @RequestBody DatosDocumentoRequest datos) {
        return ResponseEntity.ok(documentoService.actualizarDatos(id, datos));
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
