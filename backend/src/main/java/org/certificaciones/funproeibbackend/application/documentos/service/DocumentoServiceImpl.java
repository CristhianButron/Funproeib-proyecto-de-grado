package org.certificaciones.funproeibbackend.application.documentos.service;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoVersionResponse;
import org.certificaciones.funproeibbackend.application.documentos.dto.ExpedienteResponse;
import org.certificaciones.funproeibbackend.application.documentos.usecase.DocumentoService;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.application.port.AccesoPrograma;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.port.UsuarioActual;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.DocumentoVersion;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.validation.TipoArchivoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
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
    private final UsuarioActual usuarioActual;
    private final UsuarioRepository usuarioRepository;
    private final EmailService emailService;

    @Override
    @Transactional
    public DocumentoResponse registrar(DocumentoRequest request) {
        Postulacion postulacion = buscarPostulacionEditable(request.getIdPostulacion());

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

        // El enlace se abre desde la ficha del revisor: solo direcciones web, nunca "javascript:" u otros esquemas.
        if (!request.getRutaArchivo().strip().matches("(?i)https?://\\S+")) {
            throw new BusinessException("El enlace debe empezar con http:// o https://");
        }

        return entregar(documentoPara(postulacion, reqDocumento), request.getRutaArchivo().strip(), TipoDocumento.ENLACE);
    }

    @Override
    @Transactional
    public DocumentoResponse subirArchivo(Long idPostulacion, Long idReqDocumento, ArchivoSubido archivo) {
        Postulacion postulacion = buscarPostulacionEditable(idPostulacion);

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

        // Se comprueba antes de guardar el archivo, para no subir algo que se va a rechazar.
        Documento documento = documentoPara(postulacion, reqDocumento);

        String ruta = almacenamiento.guardar("postulacion-" + idPostulacion,
                UUID.randomUUID() + "__" + sanitizar(nombreOriginal), archivo.contenido(), "No se pudo guardar el archivo");

        return entregar(documento, ruta, reqDocumento.getTipoPermitido());
    }

    private Documento documentoPara(Postulacion postulacion, ReqDocumento reqDocumento) {
        Documento documento = documentoRepository.findByPostulacionIdAndReqDocumentoId(postulacion.getId(), reqDocumento.getId())
                .orElseGet(() -> Documento.builder().postulacion(postulacion).reqDocumento(reqDocumento).build());
        documento.verificarQueAdmiteVersion();
        return documento;
    }

    private DocumentoResponse entregar(Documento documento, String ruta, TipoDocumento tipo) {
        Long idAutor = usuarioActual.id().orElse(null);
        documento.agregarVersion(ruta, tipo, idAutor, nombreDe(idAutor), LocalDateTime.now());
        Documento guardado = documentoRepository.save(documento);
        // Revisa si con este documento la postulación queda completa (docs + preguntas)
        completitudService.revisar(documento.getPostulacion().getId());
        return mapToResponse(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public ArchivoDescargable descargar(Long idDocumento) {
        Documento documento = buscarDocumento(idDocumento);
        return leer(documento.getTipo(), documento.getRutaArchivo());
    }

    @Override
    @Transactional(readOnly = true)
    public ArchivoDescargable descargarVersion(Long idDocumento, int numero) {
        DocumentoVersion version = buscarDocumento(idDocumento).version(numero)
                .orElseThrow(() -> new ResourceNotFoundException("Este documento no tiene una versión " + numero));
        return leer(version.getTipo(), version.getRutaArchivo());
    }

    private ArchivoDescargable leer(TipoDocumento tipo, String ruta) {
        if (tipo == TipoDocumento.ENLACE || ruta == null) {
            throw new BusinessException("Este documento no tiene un archivo para descargar; es un enlace");
        }
        return almacenamiento.obtener(ruta, nombreOriginalDe(tipo, ruta),
                "El archivo ya no está disponible en el servidor", "No se pudo leer el archivo");
    }

    // Nombre en disco: "<uuid>__<original-sanitizado>"; recupera la parte legible para mostrarla o forzar la descarga.
    private String nombreOriginalDe(TipoDocumento tipo, String ruta) {
        if (tipo == TipoDocumento.ENLACE || ruta == null) {
            return null;
        }
        int separador = ruta.indexOf("__");
        return separador >= 0 ? ruta.substring(separador + 2) : ruta;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoResponse> listarPorPostulacion(Long idPostulacion) {
        buscarPostulacion(idPostulacion);
        return documentoRepository.findByPostulacionId(idPostulacion).stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Recorta a los programas asignados si quien consulta es un evaluador restringido.
    @Override
    @Transactional(readOnly = true)
    public ExpedienteResponse obtenerExpediente(Long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + idUsuario));
        List<Postulacion> postulaciones = postulacionRepository.findByUsuarioId(idUsuario);
        accesoPrograma.verificarAccesoAAlguno(postulaciones.stream().map(p -> p.getPrograma().getId()).toList());

        return new ExpedienteResponse(usuario.getId(), usuario.getNombreCompleto(), usuario.getCi(),
                accesoPrograma.filtrarPorAsignacion(postulaciones, p -> p.getPrograma().getId()).stream()
                        .sorted(Comparator.comparing(Postulacion::getFechaPostulacion).thenComparing(Postulacion::getId).reversed())
                        .map(p -> new ExpedienteResponse.Postulacion(p.getId(), p.getPrograma().getNombre(), p.getPrograma().getEdicion(),
                                p.getFechaPostulacion(), p.getEstado(),
                                documentoRepository.findByPostulacionId(p.getId()).stream().map(this::mapToResponse).toList()))
                        .toList());
    }

    @Override
    @Transactional
    public DocumentoResponse aprobar(Long idDocumento) {
        Documento documento = buscarDocumentoParaActualizar(idDocumento);
        Long idRevisor = usuarioActual.id().orElse(null);
        documento.aprobar(idRevisor, nombreDe(idRevisor), LocalDateTime.now());
        return mapToResponse(documentoRepository.save(documento));
    }

    @Override
    @Transactional
    public DocumentoResponse observar(Long idDocumento, String motivo) {
        Documento documento = buscarDocumentoParaActualizar(idDocumento);
        Long idRevisor = usuarioActual.id().orElse(null);
        documento.observar(motivo, idRevisor, nombreDe(idRevisor), LocalDateTime.now());
        Documento guardado = documentoRepository.save(documento);

        // Si era obligatorio, la postulación vuelve a INCOMPLETA hasta que llegue la corrección.
        Postulacion postulacion = documento.getPostulacion();
        completitudService.revisar(postulacion.getId());
        Usuario postulante = postulacion.getUsuario();
        emailService.enviarDocumentoObservado(postulante.getCorreo(), postulante.getNombre(), postulacion.getPrograma().getNombre(),
                documento.getReqDocumento().getNombreDocumento(), motivo.strip(), postulacion.getId(), idDocumento);
        return mapToResponse(guardado);
    }

    @Override
    @Transactional
    public void eliminar(Long idDocumento) {
        Documento documento = buscarDocumentoParaActualizar(idDocumento);
        exigirEnTramite(documento.getPostulacion());
        if (!documento.puedeQuitarse()) {
            throw new BusinessException("No se puede quitar un documento que ya fue revisado: su historial se conserva");
        }

        Long idPostulacion = documento.getPostulacion().getId();
        documento.rutasDeArchivos().forEach(ruta -> almacenamiento.eliminar(ruta, "No se pudo borrar el archivo del documento"));
        documentoRepository.delete(documento);
        completitudService.revisar(idPostulacion);
    }

    // Todo cambio bloquea primero la postulación y recién después lee el documento: así no se cruzan una revisión y una entrega.
    private Postulacion buscarPostulacionEditable(Long id) {
        Postulacion postulacion = postulacionRepository.findByIdParaActualizar(id)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + id));
        accesoPrograma.verificarAcceso(postulacion.getPrograma().getId());
        exigirEnTramite(postulacion);
        return postulacion;
    }

    private Documento buscarDocumentoParaActualizar(Long id) {
        documentoRepository.buscarIdPostulacion(id).ifPresent(postulacionRepository::findByIdParaActualizar);
        return buscarDocumento(id);
    }

    private void exigirEnTramite(Postulacion postulacion) {
        if (!postulacion.getEstado().enTramite()) {
            throw new BusinessException("La postulación ya no está en trámite: sus documentos no se pueden cambiar");
        }
    }

    private String nombreDe(Long idUsuario) {
        return idUsuario == null ? null : usuarioRepository.findById(idUsuario).map(Usuario::getNombreCompleto).orElse(null);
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
        // Quién revisó es información interna, igual que el historial de estados: el postulante solo ve el resultado y el motivo.
        boolean esDelPostulante = usuarioActual.id().filter(d.getPostulacion().getUsuario().getId()::equals).isPresent();
        List<DocumentoVersionResponse> versiones = d.getVersiones().stream().map(v -> mapToResponse(v, !esDelPostulante)).toList();
        return DocumentoResponse.builder()
                .id(d.getId())
                .idPostulacion(d.getPostulacion().getId())
                .idReqDocumento(d.getReqDocumento().getId())
                .nombreReqDocumento(d.getReqDocumento().getNombreDocumento())
                .rutaArchivo(d.getRutaArchivo())
                .nombreArchivo(nombreOriginalDe(d.getTipo(), d.getRutaArchivo()))
                .tipo(d.getTipo())
                .fechaCarga(d.getFechaCarga())
                .estado(d.getEstado())
                .motivo(versiones.isEmpty() ? null : versiones.get(versiones.size() - 1).getMotivo())
                .puedeQuitarse(d.puedeQuitarse() && d.getPostulacion().getEstado().enTramite())
                .versiones(versiones)
                .build();
    }

    private DocumentoVersionResponse mapToResponse(DocumentoVersion v, boolean conRevisor) {
        return DocumentoVersionResponse.builder()
                .numero(v.getNumero())
                .tipo(v.getTipo())
                .enlace(v.getTipo() == TipoDocumento.ENLACE ? v.getRutaArchivo() : null)
                .nombreArchivo(nombreOriginalDe(v.getTipo(), v.getRutaArchivo()))
                .fechaCarga(v.getFechaCarga())
                .nombreAutor(v.getNombreAutor())
                .estado(v.getEstado())
                .motivo(v.getMotivo())
                .nombreRevisor(conRevisor ? v.getNombreRevisor() : null)
                .fechaRevision(v.getFechaRevision())
                .build();
    }
}
