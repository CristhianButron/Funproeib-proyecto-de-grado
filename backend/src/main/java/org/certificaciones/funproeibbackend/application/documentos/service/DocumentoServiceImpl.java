package org.certificaciones.funproeibbackend.application.documentos.service;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.usecase.DocumentoService;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.validation.TipoArchivoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentoServiceImpl implements DocumentoService {

    // Un ReqDocumento pide exactamente uno de estos formatos: el postulante solo puede subir el de ESE requisito.
    private static final Map<TipoDocumento, Map<String, String>> EXTENSIONES_POR_TIPO = Map.of(
            TipoDocumento.PDF, Map.of("pdf", "application/pdf"),
            TipoDocumento.WORD, Map.of(
                    "doc", "application/msword",
                    "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            TipoDocumento.PNG, Map.of("png", "image/png")
    );
    private static final long TAMANO_MAXIMO_BYTES = 10L * 1024 * 1024;

    private final DocumentoRepository documentoRepository;
    private final PostulacionRepository postulacionRepository;
    private final ReqDocumentoRepository reqDocumentoRepository;
    private final PostulacionCompletitudService completitudService;
    private final AlmacenamientoArchivos almacenamiento;
    private final AccesoPrograma accesoPrograma;

    @Override
    @Transactional
    public DocumentoResponse registrar(DocumentoRequest request) {
        Postulacion postulacion = buscarPostulacion(request.getIdPostulacion());

        ReqDocumento reqDocumento = reqDocumentoRepository.findById(request.getIdReqDocumento())
                .orElseThrow(() -> new ResourceNotFoundException("Requisito de documento no encontrado con id: " + request.getIdReqDocumento()));
        postulacion.verificarQueEsDeSuPrograma(reqDocumento.getPrograma());

        if (!reqDocumento.getTipoPermitido().equals(request.getTipo())) {
            throw new BusinessException("El tipo de documento no coincide con el tipo permitido: " + reqDocumento.getTipoPermitido());
        }
        // Un archivo solo entra por subirArchivo(): aceptar aquí una ruta permitiría apuntar al archivo de otra persona.
        if (request.getTipo() != TipoDocumento.ENLACE) {
            throw new BusinessException("Este requisito espera un archivo: súbelo en vez de indicar su ruta");
        }

        Documento documento = Documento.builder()
                .postulacion(postulacion)
                .reqDocumento(reqDocumento)
                .rutaArchivo(request.getRutaArchivo())
                .tipo(request.getTipo())
                .fechaCarga(LocalDate.now())
                .verificado(false)
                .build();

        Documento guardado = documentoRepository.save(documento);

        // Revisa si con este documento la postulación queda completa (docs + preguntas)
        completitudService.revisar(postulacion.getId());

        return mapToResponse(guardado);
    }

    @Override
    @Transactional
    public DocumentoResponse subirArchivo(Long idPostulacion, Long idReqDocumento, ArchivoSubido archivo) {
        Postulacion postulacion = buscarPostulacion(idPostulacion);

        ReqDocumento reqDocumento = reqDocumentoRepository.findById(idReqDocumento)
                .orElseThrow(() -> new ResourceNotFoundException("Requisito de documento no encontrado con id: " + idReqDocumento));
        postulacion.verificarQueEsDeSuPrograma(reqDocumento.getPrograma());

        if (reqDocumento.getTipoPermitido() == TipoDocumento.ENLACE) {
            throw new BusinessException("Este requisito espera un enlace, no un archivo. Usa el campo de enlace.");
        }

        if (archivo == null || archivo.estaVacio()) {
            throw new BusinessException("Debes seleccionar un archivo");
        }
        if (archivo.tamano() > TAMANO_MAXIMO_BYTES) {
            throw new BusinessException("El archivo supera el tamaño máximo permitido (10MB)");
        }

        Map<String, String> extensionesPermitidas = EXTENSIONES_POR_TIPO.get(reqDocumento.getTipoPermitido());
        String nombreOriginal = archivo.nombreOriginal() == null || archivo.nombreOriginal().isBlank()
                ? "archivo" : archivo.nombreOriginal();
        String extension = archivo.extension();
        if (!extensionesPermitidas.containsKey(extension)) {
            String archivoRecibido = extension.isBlank() ? "no tiene extensión" : "es ." + extension;
            throw new BusinessException("Este requisito solo acepta " + descripcionFormato(reqDocumento.getTipoPermitido())
                    + ". El archivo que subiste " + archivoRecibido);
        }

        // No alcanza con la extensión: compara los primeros bytes reales contra la firma esperada (ver TipoArchivoValidator).
        if (!TipoArchivoValidator.contenidoCoincideConExtension(archivo.contenido(), extension)) {
            throw new BusinessException("El contenido del archivo no corresponde a un " + extension.toUpperCase()
                    + " válido (¿se renombró un archivo de otro tipo?)");
        }

        String ruta = almacenamiento.guardar("postulacion-" + idPostulacion,
                UUID.randomUUID() + "__" + sanitizar(nombreOriginal), archivo.contenido(), "No se pudo guardar el archivo");

        Documento documento = Documento.builder()
                .postulacion(postulacion)
                .reqDocumento(reqDocumento)
                .rutaArchivo(ruta)
                .tipo(reqDocumento.getTipoPermitido())
                .fechaCarga(LocalDate.now())
                .verificado(false)
                .build();

        Documento guardado = documentoRepository.save(documento);
        completitudService.revisar(postulacion.getId());
        return mapToResponse(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public ArchivoDescargable descargar(Long idDocumento) {
        Documento documento = buscarDocumento(idDocumento);

        if (documento.getTipo() == TipoDocumento.ENLACE || documento.getRutaArchivo() == null) {
            throw new BusinessException("Este documento no tiene un archivo para descargar; es un enlace");
        }

        return almacenamiento.obtener(documento.getRutaArchivo(), nombreOriginalDe(documento),
                "El archivo ya no está disponible en el servidor", "No se pudo leer el archivo");
    }

    // Nombre en disco: "<uuid>__<original-sanitizado>"; recupera la parte legible para mostrarla o forzar la descarga.
    private String nombreOriginalDe(Documento documento) {
        if (documento.getTipo() == TipoDocumento.ENLACE || documento.getRutaArchivo() == null) {
            return null;
        }
        int separador = documento.getRutaArchivo().indexOf("__");
        return separador >= 0 ? documento.getRutaArchivo().substring(separador + 2) : documento.getRutaArchivo();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoResponse> listarPorPostulacion(Long idPostulacion) {
        buscarPostulacion(idPostulacion);
        return documentoRepository.findByPostulacionId(idPostulacion).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public DocumentoResponse verificar(Long idDocumento) {
        Documento documento = buscarDocumento(idDocumento);
        documento.setVerificado(true);
        return mapToResponse(documentoRepository.save(documento));
    }

    // No se puede borrar un documento ya verificado, salvo que sea un ADMIN corrigiéndolo desde la ficha del postulante.
    @Override
    @Transactional
    public void eliminar(Long idDocumento, boolean esAdmin) {
        Documento documento = buscarDocumento(idDocumento);

        if (!esAdmin && Boolean.TRUE.equals(documento.getVerificado())) {
            throw new BusinessException("No se puede eliminar un documento ya verificado");
        }

        Long idPostulacion = documento.getPostulacion().getId();

        if (documento.getTipo() != TipoDocumento.ENLACE && documento.getRutaArchivo() != null) {
            almacenamiento.eliminar(documento.getRutaArchivo(), "No se pudo borrar el archivo del documento");
        }

        documentoRepository.delete(documento);
        completitudService.revisar(idPostulacion);
    }

    @Override
    @Transactional
    public void verificarTodosDePostulacion(Long idPostulacion) {
        List<Documento> documentos = documentoRepository.findByPostulacionId(idPostulacion);
        if (documentos.isEmpty()) {
            throw new BusinessException("La postulación no tiene documentos registrados");
        }
        documentos.forEach(d -> d.setVerificado(true));
        documentoRepository.saveAll(documentos);
    }

    // Todo documento se alcanza por aquí o por buscarDocumento(): ambos exigen acceso al programa de la postulación.
    private Postulacion buscarPostulacion(Long id) {
        Postulacion postulacion = postulacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + id));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());
        return postulacion;
    }

    private Documento buscarDocumento(Long id) {
        Documento documento = documentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Documento no encontrado con id: " + id));
        accesoPrograma.verificarAcceso(documento.getPostulacion().getPrograma().getId());
        return documento;
    }

    private String descripcionFormato(TipoDocumento tipo) {
        return switch (tipo) {
            case PDF -> "archivos PDF (.pdf)";
            case WORD -> "archivos Word (.doc, .docx)";
            case PNG -> "imágenes PNG (.png)";
            case ENLACE -> "un enlace";
        };
    }

    private String sanitizar(String nombreArchivo) {
        String limpio = nombreArchivo.replaceAll("[^a-zA-Z0-9._-]", "_");
        return limpio.length() > 100 ? limpio.substring(limpio.length() - 100) : limpio;
    }

    private DocumentoResponse mapToResponse(Documento d) {
        return DocumentoResponse.builder()
                .id(d.getId())
                .idPostulacion(d.getPostulacion().getId())
                .idReqDocumento(d.getReqDocumento().getId())
                .nombreReqDocumento(d.getReqDocumento().getNombreDocumento())
                .rutaArchivo(d.getRutaArchivo())
                .nombreArchivo(nombreOriginalDe(d))
                .tipo(d.getTipo())
                .fechaCarga(d.getFechaCarga())
                .verificado(d.getVerificado())
                .build();
    }
}
