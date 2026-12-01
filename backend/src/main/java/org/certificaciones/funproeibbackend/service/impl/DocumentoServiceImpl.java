package org.certificaciones.funproeibbackend.service.impl;

import org.certificaciones.funproeibbackend.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.exception.BusinessException;
import org.certificaciones.funproeibbackend.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.model.Documento;
import org.certificaciones.funproeibbackend.model.Postulacion;
import org.certificaciones.funproeibbackend.model.ReqDocumento;
import org.certificaciones.funproeibbackend.model.enums.TipoDocumento;
import org.certificaciones.funproeibbackend.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.service.DocumentoService;
import org.certificaciones.funproeibbackend.service.PostulacionCompletitudService;
import org.certificaciones.funproeibbackend.util.ArchivoUtil;
import org.certificaciones.funproeibbackend.util.TipoArchivoValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentoServiceImpl implements DocumentoService {

    // Un ReqDocumento pide exactamente uno de estos tres formatos (ver
    // TipoDocumento): el postulante solo puede subir el que corresponda a
    // ESE requisito en concreto, no cualquiera de los tres.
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

    @Value("${app.uploads.dir:uploads}")
    private String uploadsDir;

    @Override
    @Transactional
    public DocumentoResponse registrar(DocumentoRequest request) {
        Postulacion postulacion = postulacionRepository.findById(request.getIdPostulacion())
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + request.getIdPostulacion()));

        ReqDocumento reqDocumento = reqDocumentoRepository.findById(request.getIdReqDocumento())
                .orElseThrow(() -> new ResourceNotFoundException("Requisito de documento no encontrado con id: " + request.getIdReqDocumento()));

        if (!reqDocumento.getTipoPermitido().equals(request.getTipo())) {
            throw new BusinessException("El tipo de documento no coincide con el tipo permitido: " + reqDocumento.getTipoPermitido());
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
    public DocumentoResponse subirArchivo(Long idPostulacion, Long idReqDocumento, MultipartFile archivo) {
        Postulacion postulacion = postulacionRepository.findById(idPostulacion)
                .orElseThrow(() -> new ResourceNotFoundException("Postulación no encontrada con id: " + idPostulacion));

        ReqDocumento reqDocumento = reqDocumentoRepository.findById(idReqDocumento)
                .orElseThrow(() -> new ResourceNotFoundException("Requisito de documento no encontrado con id: " + idReqDocumento));

        if (reqDocumento.getTipoPermitido() == TipoDocumento.ENLACE) {
            throw new BusinessException("Este requisito espera un enlace, no un archivo. Usa el campo de enlace.");
        }

        if (archivo == null || archivo.isEmpty()) {
            throw new BusinessException("Debes seleccionar un archivo");
        }
        if (archivo.getSize() > TAMANO_MAXIMO_BYTES) {
            throw new BusinessException("El archivo supera el tamaño máximo permitido (10MB)");
        }

        Map<String, String> extensionesPermitidas = EXTENSIONES_POR_TIPO.get(reqDocumento.getTipoPermitido());
        String nombreOriginal = StringUtils.cleanPath(
                archivo.getOriginalFilename() == null || archivo.getOriginalFilename().isBlank()
                        ? "archivo" : archivo.getOriginalFilename());
        String extension = ArchivoUtil.obtenerExtension(nombreOriginal);
        if (!extensionesPermitidas.containsKey(extension)) {
            String archivoRecibido = extension.isBlank() ? "no tiene extensión" : "es ." + extension;
            throw new BusinessException("Este requisito solo acepta " + descripcionFormato(reqDocumento.getTipoPermitido())
                    + ". El archivo que subiste " + archivoRecibido);
        }

        try {
            // No alcanza con confiar en la extensión del nombre de archivo:
            // cualquiera puede renombrar un video pesado a "foto.jpg" para
            // saltarse el filtro de arriba. Esto compara los primeros bytes
            // reales del archivo contra la firma que ese formato debería
            // tener (ver TipoArchivoValidator).
            byte[] cabecera = archivo.getBytes();
            if (!TipoArchivoValidator.contenidoCoincideConExtension(cabecera, extension)) {
                throw new BusinessException("El contenido del archivo no corresponde a un " + extension.toUpperCase()
                        + " válido (¿se renombró un archivo de otro tipo?)");
            }

            Path carpetaPostulacion = Paths.get(uploadsDir, "postulacion-" + idPostulacion).toAbsolutePath().normalize();
            Files.createDirectories(carpetaPostulacion);

            String nombreGuardado = UUID.randomUUID() + "__" + sanitizar(nombreOriginal);
            Path destino = carpetaPostulacion.resolve(nombreGuardado).normalize();
            if (!destino.startsWith(carpetaPostulacion)) {
                throw new BusinessException("Nombre de archivo inválido");
            }
            archivo.transferTo(destino);

            Documento documento = Documento.builder()
                    .postulacion(postulacion)
                    .reqDocumento(reqDocumento)
                    .rutaArchivo("postulacion-" + idPostulacion + "/" + nombreGuardado)
                    .tipo(reqDocumento.getTipoPermitido())
                    .fechaCarga(LocalDate.now())
                    .verificado(false)
                    .build();

            Documento guardado = documentoRepository.save(documento);
            completitudService.revisar(postulacion.getId());
            return mapToResponse(guardado);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el archivo", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ArchivoDescargable descargar(Long idDocumento) {
        Documento documento = documentoRepository.findById(idDocumento)
                .orElseThrow(() -> new ResourceNotFoundException("Documento no encontrado con id: " + idDocumento));

        if (documento.getTipo() == TipoDocumento.ENLACE || documento.getRutaArchivo() == null) {
            throw new BusinessException("Este documento no tiene un archivo para descargar; es un enlace");
        }

        return ArchivoUtil.resolverDescargable(uploadsDir, documento.getRutaArchivo(), nombreOriginalDe(documento),
                "El archivo ya no está disponible en el servidor", "No se pudo leer el archivo");
    }

    // El nombre guardado en disco es "<uuid>__<nombre-original-sanitizado>"
    // (ver subirArchivo); esto recupera la parte legible para mostrarla o
    // para forzar la descarga con ese nombre en vez del UUID interno.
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
        return documentoRepository.findByPostulacionId(idPostulacion).stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional
    public DocumentoResponse verificar(Long idDocumento) {
        Documento documento = documentoRepository.findById(idDocumento)
                .orElseThrow(() -> new ResourceNotFoundException("Documento no encontrado con id: " + idDocumento));
        documento.setVerificado(true);
        return mapToResponse(documentoRepository.save(documento));
    }

    // Para poder borrar/reemplazar un documento si la persona se equivocó al
    // subirlo, pero no después de que un admin ya lo verificó -en ese punto
    // ya no es "corregir un error", sino deshacer una revisión hecha-, salvo
    // que quien borra sea justamente un ADMIN corrigiendo el documento desde
    // la ficha del postulante/beneficiario.
    @Override
    @Transactional
    public void eliminar(Long idDocumento, boolean esAdmin) {
        Documento documento = documentoRepository.findById(idDocumento)
                .orElseThrow(() -> new ResourceNotFoundException("Documento no encontrado con id: " + idDocumento));

        if (!esAdmin && Boolean.TRUE.equals(documento.getVerificado())) {
            throw new BusinessException("No se puede eliminar un documento ya verificado");
        }

        Long idPostulacion = documento.getPostulacion().getId();

        if (documento.getTipo() != TipoDocumento.ENLACE && documento.getRutaArchivo() != null) {
            try {
                Path raiz = Paths.get(uploadsDir).toAbsolutePath().normalize();
                Path ruta = raiz.resolve(documento.getRutaArchivo()).normalize();
                if (ruta.startsWith(raiz)) {
                    Files.deleteIfExists(ruta);
                }
            } catch (IOException e) {
                // No vale la pena fallar el borrado del registro por esto: el
                // archivo huérfano en disco no es un problema visible para
                // nadie, a diferencia de dejar el documento atascado en la BD.
                throw new UncheckedIOException("No se pudo borrar el archivo del documento", e);
            }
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
