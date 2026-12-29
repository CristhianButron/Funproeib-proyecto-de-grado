package org.certificaciones.funproeibbackend.application.documentos.service;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoRequest;
import org.certificaciones.funproeibbackend.application.documentos.dto.DocumentoResponse;
import org.certificaciones.funproeibbackend.application.postulaciones.usecase.PostulacionCompletitudService;
import java.util.Set;
import java.util.List;
import org.certificaciones.funproeibbackend.infrastructure.security.AccesoProgramaService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.certificaciones.funproeibbackend.infrastructure.storage.AlmacenamientoArchivosLocal;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.domain.model.Documento;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoPostulacion;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoDocumento;
import org.certificaciones.funproeibbackend.domain.repository.DocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.PostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.certificaciones.funproeibbackend.application.documentos.dto.DatosDocumentoRequest;
import org.certificaciones.funproeibbackend.domain.model.enums.AccionDocumento;
import org.certificaciones.funproeibbackend.domain.repository.AccesoDocumentoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DocumentoService - carga de documentos")
class DocumentoServiceImplTest {

    private static final DatosDocumentoRequest SIN_DATOS = new DatosDocumentoRequest(null, null);
    private static final byte[] PDF_VALIDO = "%PDF-1.4\ncontenido".getBytes();

    @Mock private DocumentoRepository documentoRepository;
    @Mock private PostulacionRepository postulacionRepository;
    @Mock private ReqDocumentoRepository reqDocumentoRepository;
    @Mock private PostulacionCompletitudService completitudService;
    @Mock private UsuarioRepository usuarioRepository;
    @Mock private EmailService emailService;
    @Mock private AccesoDocumentoRepository accesoRepository;

    private DocumentoServiceImpl service;

    @TempDir
    Path carpetaSubidas;

    private Programa programa;
    private Postulacion postulacion;
    private ReqDocumento reqArchivo;
    private ReqDocumento reqEnlace;
    private DocumentoRequest request;

    @BeforeEach
    void setUp() {
        programa = Programa.builder().id(2L).nombre("Diplomado EIB").build();
        postulacion = Postulacion.builder().id(5L).programa(programa).usuario(Usuario.builder().id(3L).build())
                .estado(EstadoPostulacion.INCOMPLETA).build();
        reqArchivo = ReqDocumento.builder().id(7L).programa(programa)
                .nombreDocumento("Hoja de vida").obligatorio(true)
                .tipoPermitido(TipoDocumento.PDF).build();
        reqEnlace = ReqDocumento.builder().id(8L).programa(programa)
                .nombreDocumento("Carta de recomendación").obligatorio(false)
                .tipoPermitido(TipoDocumento.ENLACE).build();

        request = new DocumentoRequest();
        request.setIdPostulacion(5L);
        request.setIdReqDocumento(7L);
        request.setRutaArchivo("hoja-vida.pdf");
        request.setTipo(TipoDocumento.PDF);

        service = new DocumentoServiceImpl(documentoRepository, postulacionRepository, reqDocumentoRepository,
                completitudService, new AlmacenamientoArchivosLocal(carpetaSubidas.toString()), new AccesoProgramaService(),
                Optional::empty, usuarioRepository, emailService,
                new RegistroAccesosDocumento(accesoRepository, Optional::empty, usuarioRepository));
    }

    @Test
    @DisplayName("Rechaza si el tipo de archivo no coincide con el permitido")
    void registrar_tipoNoPermitido_lanzaExcepcion() {
        request.setTipo(TipoDocumento.ENLACE); // requisito exige PDF
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(7L)).thenReturn(Optional.of(reqArchivo));

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tipo");
        verify(documentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Al registrar un documento válido, guarda y dispara la revisión de completitud")
    void registrar_valido_guardaYRevisaCompletitud() {
        request.setIdReqDocumento(8L);
        request.setTipo(TipoDocumento.ENLACE);
        request.setRutaArchivo("https://ejemplo.com/carta.pdf");
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(8L)).thenReturn(Optional.of(reqEnlace));
        when(documentoRepository.save(any(Documento.class))).thenAnswer(inv -> inv.getArgument(0));

        service.registrar(request);

        verify(documentoRepository).save(any(Documento.class));
        verify(completitudService).revisar(5L);
    }

    @Test
    @DisplayName("Rechaza registrar por ruta un requisito de archivo: permitiría apuntar al carnet de otra persona")
    void registrar_rutaDeArchivoAjeno_lanzaExcepcion() {
        request.setRutaArchivo("usuario-3/carnet-anverso.jpg");
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(7L)).thenReturn(Optional.of(reqArchivo));

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("súbelo");
        verify(documentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza un enlace que no sea una dirección web: se abre en el navegador de quien revisa")
    void registrar_enlacePeligroso_lanzaExcepcion() {
        request.setIdReqDocumento(8L);
        request.setTipo(TipoDocumento.ENLACE);
        request.setRutaArchivo("javascript:alert(1)//https://ejemplo.com");
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(8L)).thenReturn(Optional.of(reqEnlace));

        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(BusinessException.class).hasMessageContaining("http");
        verify(documentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("No se suben ni quitan documentos de una postulación que ya no está en trámite")
    void fueraDeTramite_noSeCambia() {
        postulacion = Postulacion.builder().id(5L).programa(programa).usuario(Usuario.builder().id(3L).build())
                .estado(EstadoPostulacion.EVALUADA).build();
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(documentoRepository.findById(10L)).thenReturn(Optional.of(Documento.builder().id(10L).postulacion(postulacion).build()));

        assertThatThrownBy(() -> service.subirArchivo(5L, 7L, new ArchivoSubido("cv.pdf", PDF_VALIDO), SIN_DATOS))
                .isInstanceOf(BusinessException.class).hasMessageContaining("trámite");
        assertThatThrownBy(() -> service.eliminar(10L)).isInstanceOf(BusinessException.class).hasMessageContaining("trámite");
        verify(documentoRepository, never()).delete(any());
        assertThat(carpetaSubidas).isEmptyDirectory();
    }

    @Test
    @DisplayName("Un evaluador restringido no lista, descarga ni toca documentos de otros programas")
    void evaluadorDeOtroPrograma_sinAcceso() {
        var auth = new UsernamePasswordAuthenticationToken("9", null, List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR")));
        auth.setDetails(Set.of(99L));
        SecurityContextHolder.getContext().setAuthentication(auth);
        try {
            Documento documento = Documento.builder().id(10L).postulacion(postulacion).reqDocumento(reqArchivo)
                    .rutaArchivo("postulacion-5/x__cv.pdf").tipo(TipoDocumento.PDF).build();
            when(postulacionRepository.findById(5L)).thenReturn(Optional.of(postulacion));
            when(documentoRepository.findById(10L)).thenReturn(Optional.of(documento));

            assertThatThrownBy(() -> service.listarPorPostulacion(5L)).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.descargar(10L, AccionDocumento.CONSULTA)).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.aprobar(10L)).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.observar(10L, "x")).isInstanceOf(AccessDeniedException.class);
            assertThatThrownBy(() -> service.descargarVersion(10L, 1, AccionDocumento.CONSULTA)).isInstanceOf(AccessDeniedException.class);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("Sube un archivo válido, lo guarda en disco y dispara la revisión de completitud")
    void subirArchivo_valido_guardaEnDiscoYRevisaCompletitud() {
        ArchivoSubido archivo = new ArchivoSubido("hoja-vida.pdf", PDF_VALIDO);
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(7L)).thenReturn(Optional.of(reqArchivo));
        when(documentoRepository.save(any(Documento.class))).thenAnswer(inv -> inv.getArgument(0));

        DocumentoResponse res = service.subirArchivo(5L, 7L, archivo, SIN_DATOS);

        assertThat(res.getRutaArchivo()).startsWith("postulacion-5/").endsWith("hoja-vida.pdf");
        assertThat(res.getNombreArchivo()).isEqualTo("hoja-vida.pdf");
        assertThat(carpetaSubidas.resolve(res.getRutaArchivo())).exists();
        verify(completitudService).revisar(5L);
    }

    @Test
    @DisplayName("Rechaza una extensión de archivo no permitida")
    void subirArchivo_extensionNoPermitida_lanzaExcepcion() {
        ArchivoSubido archivo = new ArchivoSubido("virus.exe", "x".getBytes());
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(7L)).thenReturn(Optional.of(reqArchivo));

        assertThatThrownBy(() -> service.subirArchivo(5L, 7L, archivo, SIN_DATOS))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("solo acepta archivos PDF");
        verify(documentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza un .docx si el requisito pide específicamente PDF")
    void subirArchivo_requisitoPdfRecibeDocx_lanzaExcepcion() {
        ArchivoSubido archivo = new ArchivoSubido("hoja-vida.docx", "x".getBytes());
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(7L)).thenReturn(Optional.of(reqArchivo));

        assertThatThrownBy(() -> service.subirArchivo(5L, 7L, archivo, SIN_DATOS))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("solo acepta archivos PDF");
        verify(documentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Sube un .docx cuando el requisito pide Word, y guarda el documento con tipo WORD")
    void subirArchivo_requisitoWord_aceptaDocxYGuardaTipoWord() {
        ReqDocumento reqWord = ReqDocumento.builder().id(9L).programa(programa)
                .nombreDocumento("Carta de motivación").obligatorio(true)
                .tipoPermitido(TipoDocumento.WORD).build();
        byte[] docxValido = new byte[]{0x50, 0x4B, 0x03, 0x04};
        ArchivoSubido archivo = new ArchivoSubido("motivacion.docx", docxValido);
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(9L)).thenReturn(Optional.of(reqWord));
        ArgumentCaptor<Documento> captor = ArgumentCaptor.forClass(Documento.class);
        when(documentoRepository.save(captor.capture())).thenAnswer(inv -> inv.getArgument(0));

        service.subirArchivo(5L, 9L, archivo, SIN_DATOS);

        assertThat(captor.getValue().getTipo()).isEqualTo(TipoDocumento.WORD);
    }

    @Test
    @DisplayName("Rechaza un .pdf si el requisito pide específicamente PNG")
    void subirArchivo_requisitoPng_rechazaPdf() {
        ReqDocumento reqPng = ReqDocumento.builder().id(10L).programa(programa)
                .nombreDocumento("Foto carnet").obligatorio(true)
                .tipoPermitido(TipoDocumento.PNG).build();
        ArchivoSubido archivo = new ArchivoSubido("foto.pdf", PDF_VALIDO);
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(10L)).thenReturn(Optional.of(reqPng));

        assertThatThrownBy(() -> service.subirArchivo(5L, 10L, archivo, SIN_DATOS))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("solo acepta imágenes PNG");
        verify(documentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rechaza subir un archivo si el requisito espera un enlace")
    void subirArchivo_requisitoEsperaEnlace_lanzaExcepcion() {
        ArchivoSubido archivo = new ArchivoSubido("carta.pdf", "x".getBytes());
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(8L)).thenReturn(Optional.of(reqEnlace));

        assertThatThrownBy(() -> service.subirArchivo(5L, 8L, archivo, SIN_DATOS))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("enlace");
        verify(documentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Descarga un archivo previamente subido")
    void descargar_archivoExistente_devuelveRecurso() {
        ArchivoSubido archivo = new ArchivoSubido("hoja-vida.pdf", PDF_VALIDO);
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(7L)).thenReturn(Optional.of(reqArchivo));

        ArgumentCaptor<Documento> captor = ArgumentCaptor.forClass(Documento.class);
        when(documentoRepository.save(captor.capture())).thenAnswer(inv -> {
            Documento d = inv.getArgument(0);
            d.setId(99L);
            return d;
        });
        DocumentoResponse subido = service.subirArchivo(5L, 7L, archivo, SIN_DATOS);

        when(documentoRepository.findById(99L)).thenReturn(Optional.of(captor.getValue()));

        ArchivoDescargable descargado = service.descargar(subido.getId(), AccionDocumento.DESCARGA);

        assertThat(descargado.getNombreArchivo()).isEqualTo("hoja-vida.pdf");
        assertThat(descargado.getContentType()).isEqualTo("application/pdf");
    }

    @Test
    @DisplayName("Rechaza descargar un documento que es un enlace, no un archivo")
    void descargar_documentoEsEnlace_lanzaExcepcion() {
        Documento documentoEnlace = Documento.builder().id(10L).postulacion(postulacion).reqDocumento(reqEnlace).build();
        documentoEnlace.agregarVersion("https://ejemplo.com/carta.pdf", TipoDocumento.ENLACE, 3L, "Ana", LocalDateTime.now());
        when(documentoRepository.findById(10L)).thenReturn(Optional.of(documentoEnlace));

        assertThatThrownBy(() -> service.descargar(10L, AccionDocumento.CONSULTA))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("enlace");
        verifyNoInteractions(accesoRepository);
    }

    @Test
    @DisplayName("Rechaza un archivo o un enlace para un requisito de otro programa")
    void requisitoDeOtroPrograma_lanzaExcepcion() {
        Programa otro = Programa.builder().id(99L).build();
        reqArchivo.setPrograma(otro);
        reqEnlace.setPrograma(otro);
        request.setIdReqDocumento(8L);
        request.setTipo(TipoDocumento.ENLACE);
        when(postulacionRepository.findByIdParaActualizar(5L)).thenReturn(Optional.of(postulacion));
        when(reqDocumentoRepository.findById(7L)).thenReturn(Optional.of(reqArchivo));
        when(reqDocumentoRepository.findById(8L)).thenReturn(Optional.of(reqEnlace));

        assertThatThrownBy(() -> service.subirArchivo(5L, 7L, new ArchivoSubido("cv.pdf", PDF_VALIDO), SIN_DATOS))
                .isInstanceOf(BusinessException.class).hasMessageContaining("programa");
        assertThatThrownBy(() -> service.registrar(request))
                .isInstanceOf(BusinessException.class).hasMessageContaining("programa");
        verify(documentoRepository, never()).save(any());
        assertThat(carpetaSubidas).isEmptyDirectory();
    }
}
