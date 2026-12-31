package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.certificaciones.funproeibbackend.application.usuarios.service.BajaDeCuentaService;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: clasificar y buscar documentos")
class BuscarDocumentosIntegrationTest {

    private static final Set<Permiso> VER = Set.of(Permiso.POSTULANTES_VER);

    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private BajaDeCuentaService bajaDeCuenta;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager em;
    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mockMvc;

    private String admin;
    private Long idAna;
    private String ana;
    private Long programaA;
    private Long programaB;
    // Apellido único: la base de pruebas puede tener documentos de otras personas.
    private String apellido;
    private Long tituloDeAna;
    private Long carnetDeAna;
    private Long tituloDeLuis;

    @TempDir
    static Path carpetaSubidas;

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("app.uploads.dir", () -> carpetaSubidas.toString());
    }

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        admin = "Bearer " + jwtService.generarToken(usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow().getId(),
                RolUsuario.ADMIN, Set.of(), Set.of());
        apellido = "Núñez" + System.nanoTime();
        idAna = crearUsuario("Ana");
        ana = postulante(idAna);
        Long idLuis = crearUsuario("Luis");

        programaA = crearPrograma("Taller A ");
        programaB = crearPrograma("Taller B ");
        Long tituloA = crearRequisito(programaA, "Título profesional", "ACADEMICO", "PDF");
        Long carnetA = crearRequisito(programaA, "Copia de carnet", "IDENTIDAD", "PDF");
        Long tituloB = crearRequisito(programaB, "Título profesional", null, "PDF");
        Long postulacionAna = postular(idAna, ana, programaA);
        tituloDeAna = id(subir(ana, postulacionAna, tituloA, "Universidad Mayor de San Simón", "2020-05-10"));
        carnetDeAna = id(subir(ana, postulacionAna, carnetA, null, null));
        tituloDeLuis = id(subir(postulante(idLuis), postular(idLuis, postulante(idLuis), programaB), tituloB, null, null));
        em.flush();
        em.clear();
    }

    private Long crearUsuario(String nombre) {
        long sufijo = System.nanoTime();
        return usuarioRepository.save(Usuario.builder().nombre(nombre).apellidoPaterno(apellido).correo(nombre + sufijo + "@test.com")
                .contrasenaHash("x").ci("5" + (sufijo % 100000000L)).rol(RolUsuario.POSTULANTE).fechaRegistro(LocalDate.now())
                .activo(true).emailVerificado(true).identidadVerificada(true).build()).getId();
    }

    private String postulante(Long id) {
        return "Bearer " + jwtService.generarToken(id, RolUsuario.POSTULANTE, Set.of(), Set.of());
    }

    private String evaluador(Set<Permiso> permisos, Set<Long> programas) {
        Long id = usuarioRepository.findByCorreo("evaluador@funproeib.org").orElseThrow().getId();
        return "Bearer " + jwtService.generarToken(id, RolUsuario.EVALUADOR, permisos, programas);
    }

    private Long crearPrograma(String nombre) throws Exception {
        Long id = id(enviar(post("/api/programas"), admin, Map.of("nombre", nombre + System.nanoTime(), "tipo", "TALLER",
                "fechaInicio", LocalDate.now().plusDays(10).toString(), "fechaFin", LocalDate.now().plusMonths(1).toString(), "cuposDisponibles", 10)));
        mockMvc.perform(patch("/api/programas/{id}/estado", id).header("Authorization", admin).param("estado", "ABIERTO"));
        return id;
    }

    private Long crearRequisito(Long idPrograma, String nombre, String categoria, String tipo) throws Exception {
        Map<String, Object> cuerpo = new HashMap<>(Map.of("idPrograma", idPrograma, "nombreDocumento", nombre, "obligatorio", true, "tipoPermitido", tipo));
        cuerpo.put("categoria", categoria);
        return id(enviar(post("/api/req-documentos"), admin, cuerpo));
    }

    private Long postular(Long idUsuario, String token, Long idPrograma) throws Exception {
        return id(enviar(post("/api/postulaciones"), token, Map.of("idUsuario", idUsuario, "idPrograma", idPrograma)));
    }

    private ResultActions enviar(AbstractMockHttpServletRequestBuilder<?> peticion, String token, Object cuerpo) throws Exception {
        return mockMvc.perform(peticion.header("Authorization", token).contentType("application/json").content(json.writeValueAsString(cuerpo)));
    }

    private Long id(ResultActions resultado) throws Exception {
        String cuerpo = resultado.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) json.readValue(cuerpo, Map.class).get("id")).longValue();
    }

    private ResultActions subir(String token, Long idPostulacion, Long idRequisito, String emisor, String fecha) throws Exception {
        var peticion = multipart("/api/documentos/subir")
                .file(new MockMultipartFile("archivo", "archivo.pdf", "application/pdf", "%PDF-1.4 x".getBytes()))
                .param("idPostulacion", idPostulacion.toString()).param("idReqDocumento", idRequisito.toString());
        if (emisor != null) {
            peticion.param("emisor", emisor);
        }
        if (fecha != null) {
            peticion.param("fechaEmision", fecha);
        }
        return mockMvc.perform(peticion.header("Authorization", token));
    }

    private ResultActions buscar(String token, String... parametros) throws Exception {
        var peticion = get("/api/documentos/buscar").header("Authorization", token);
        for (int i = 0; i < parametros.length; i += 2) {
            peticion.param(parametros[i], parametros[i + 1]);
        }
        return mockMvc.perform(peticion);
    }

    private List<Long> ids(ResultActions resultado) throws Exception {
        String cuerpo = resultado.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Long> ids = new ArrayList<>();
        json.readTree(cuerpo).get("contenido").forEach(d -> ids.add(d.get("id").asLong()));
        return ids;
    }

    @Test
    @DisplayName("Una corrección aparece una sola vez en la búsqueda, con el número de su versión actual")
    void numeroDeVersion() throws Exception {
        enviar(patch("/api/documentos/" + tituloDeAna + "/observar"), admin, Map.of("motivo", "Falta el sello")).andExpect(status().isOk());
        var datos = jdbc.queryForMap("SELECT id_postulacion, id_req_doc FROM documento WHERE id_documento = ?", tituloDeAna);
        subir(ana, (Long) datos.get("id_postulacion"), (Long) datos.get("id_req_doc"), null, null).andExpect(status().isCreated());
        em.flush();
        em.clear();
        buscar(admin, "texto", "titulo ana " + apellido).andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].numeroVersion").value(2)).andExpect(jsonPath("$.contenido[0].estado").value("PENDIENTE"));
    }

    @Test
    @DisplayName("Encuentra por postulante, carnet, documento y emisor, sin importar tildes, mayúsculas ni orden")
    void porTexto() throws Exception {
        assertThat(ids(buscar(admin, "texto", apellido))).containsExactly(tituloDeLuis, carnetDeAna, tituloDeAna);
        String sinTildes = apellido.replace("ú", "U").replace("ñ", "N");
        assertThat(ids(buscar(admin, "texto", "  TITULO  " + sinTildes + " ana "))).containsExactly(tituloDeAna);
        assertThat(ids(buscar(admin, "texto", "san simon " + apellido))).containsExactly(tituloDeAna);
        String ci = usuarioRepository.findById(idAna).orElseThrow().getCi();
        assertThat(ids(buscar(admin, "texto", ci))).contains(tituloDeAna, carnetDeAna).doesNotContain(tituloDeLuis);
        // Los comodines de LIKE se buscan como texto.
        assertThat(ids(buscar(admin, "texto", apellido + " %"))).isEmpty();
        assertThat(ids(buscar(admin, "texto", apellido.replace("z", "_")))).isEmpty();
    }

    @Test
    @DisplayName("Combina programa, categoría, formato, estado y fechas, con los dos días extremos incluidos")
    void porFiltros() throws Exception {
        String hoy = LocalDate.now().toString();
        String ayer = LocalDate.now().minusDays(1).toString();
        mockMvc.perform(patch("/api/documentos/{id}/aprobar", carnetDeAna).header("Authorization", admin)).andExpect(status().isOk());

        assertThat(ids(buscar(admin, "texto", apellido, "idPrograma", programaB.toString()))).containsExactly(tituloDeLuis);
        assertThat(ids(buscar(admin, "texto", apellido, "categoria", "ACADEMICO"))).containsExactly(tituloDeAna);
        assertThat(ids(buscar(admin, "texto", apellido, "estado", "APROBADO"))).containsExactly(carnetDeAna);
        assertThat(ids(buscar(admin, "texto", apellido, "formato", "PDF"))).hasSize(3);
        assertThat(ids(buscar(admin, "texto", apellido, "formato", "ENLACE"))).isEmpty();
        assertThat(ids(buscar(admin, "texto", apellido, "fechaDesde", hoy, "fechaHasta", hoy))).hasSize(3);
        assertThat(ids(buscar(admin, "texto", apellido, "fechaHasta", ayer))).isEmpty();
        assertThat(ids(buscar(admin, "texto", apellido, "categoria", "IDENTIDAD", "estado", "PENDIENTE"))).isEmpty();
        buscar(admin, "fechaDesde", hoy, "fechaHasta", ayer).andExpect(status().is(422));
        buscar(admin, "categoria", "INVENTADA").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Las páginas no repiten ni pierden documentos, y el total cuenta todos")
    void porPaginas() throws Exception {
        Set<Long> vistos = new HashSet<>();
        for (int pagina = 0; pagina < 3; pagina++) {
            ResultActions resultado = buscar(admin, "texto", apellido, "tamano", "1", "pagina", String.valueOf(pagina))
                    .andExpect(jsonPath("$.totalElementos").value(3)).andExpect(jsonPath("$.totalPaginas").value(3));
            vistos.addAll(ids(resultado));
        }
        assertThat(vistos).containsExactlyInAnyOrder(tituloDeAna, carnetDeAna, tituloDeLuis);
        buscar(admin, "tamano", "100000").andExpect(jsonPath("$.tamano").value(100));
    }

    @Test
    @DisplayName("El evaluador solo encuentra lo de sus programas, y el total no revela lo ajeno; sin asignación ve todo")
    void programasAsignados() throws Exception {
        String soloB = evaluador(VER, Set.of(programaB));
        assertThat(ids(buscar(soloB, "texto", apellido).andExpect(jsonPath("$.totalElementos").value(1)))).containsExactly(tituloDeLuis);
        buscar(soloB, "texto", apellido, "idPrograma", programaA.toString()).andExpect(jsonPath("$.totalElementos").value(0));
        assertThat(ids(buscar(evaluador(VER, Set.of()), "texto", apellido))).hasSize(3);
        // Sin el permiso, y como postulante, no se busca.
        buscar(evaluador(Set.of(Permiso.EVALUACIONES_VER), Set.of())).andExpect(status().isForbidden());
        buscar(ana).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Ver y descargar dejan una fila cada uno; un acceso rechazado no deja ninguna; solo ADMIN lee el registro")
    void registroDeAccesos() throws Exception {
        String ver = evaluador(VER, Set.of(programaA));
        mockMvc.perform(get("/api/documentos/{id}/versiones/1/archivo", tituloDeAna).header("Authorization", ver)).andExpect(status().isOk());
        mockMvc.perform(get("/api/documentos/{id}/archivo", tituloDeAna).header("Authorization", admin).param("accion", "DESCARGA")).andExpect(status().isOk());
        mockMvc.perform(get("/api/documentos/{id}/archivo", tituloDeAna).header("Authorization", evaluador(VER, Set.of(programaB))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/documentos/{id}/accesos", tituloDeAna).header("Authorization", admin))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].accion").value("DESCARGA"))
                .andExpect(jsonPath("$[0].nombreUsuario").value("Administrador Funproeib"))
                .andExpect(jsonPath("$[1].accion").value("CONSULTA"))
                .andExpect(jsonPath("$[1].numeroVersion").value(1));
        mockMvc.perform(get("/api/documentos/{id}/accesos", tituloDeAna).header("Authorization", ver)).andExpect(status().isForbidden());
        // La consulta de un archivo no se puede declarar a mano.
        mockMvc.perform(post("/api/documentos/{id}/consulta", tituloDeAna).header("Authorization", admin)).andExpect(status().is(422));
    }

    @Test
    @DisplayName("Abrir un enlace también queda registrado")
    void registroDeEnlaces() throws Exception {
        Long requisito = crearRequisito(programaA, "Portafolio", "LABORAL", "ENLACE");
        Long postulacion = jdbc.queryForObject("SELECT id_postulacion FROM documento WHERE id_documento = ?", Long.class, tituloDeAna);
        Long enlace = id(enviar(post("/api/documentos"), ana, Map.of("idPostulacion", postulacion, "idReqDocumento", requisito,
                "rutaArchivo", "https://ejemplo.com/p", "tipo", "ENLACE", "emisor", "Ministerio")));
        mockMvc.perform(post("/api/documentos/{id}/consulta", enlace).header("Authorization", admin)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/documentos/{id}/accesos", enlace).header("Authorization", admin)).andExpect(jsonPath("$.length()").value(1));
        buscar(admin, "texto", apellido, "formato", "ENLACE").andExpect(jsonPath("$.contenido[0].enlace").value("https://ejemplo.com/p"))
                .andExpect(jsonPath("$.contenido[0].numeroVersion").value(1))
                .andExpect(jsonPath("$.contenido[0].emisor").value("Ministerio"));
    }

    @Test
    @DisplayName("El revisor corrige emisor y fecha, y la búsqueda lo refleja; ni futura ni por quien no revisa")
    void corregirDatos() throws Exception {
        String revisor = evaluador(Set.of(Permiso.POSTULANTES_VER, Permiso.POSTULANTES_EDITAR), Set.of(programaA));
        enviar(patch("/api/documentos/{id}/datos", tituloDeAna), revisor, Map.of("emisor", " UPEA ", "fechaEmision", "2019-01-02"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.versiones[0].emisor").value("UPEA"))
                .andExpect(jsonPath("$.versiones[0].fechaEmision").value("2019-01-02"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));
        assertThat(ids(buscar(admin, "texto", apellido + " upea"))).containsExactly(tituloDeAna);

        enviar(patch("/api/documentos/{id}/datos", tituloDeAna), revisor, Map.of("fechaEmision", LocalDate.now().plusDays(1).toString()))
                .andExpect(status().is(422)).andExpect(jsonPath("$.mensaje").value(containsString("futura")));
        enviar(patch("/api/documentos/{id}/datos", tituloDeAna), ana, Map.of("emisor", "x")).andExpect(status().isForbidden());
        enviar(patch("/api/documentos/{id}/datos", tituloDeLuis), revisor, Map.of("emisor", "x")).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Al eliminar la cuenta se borra el registro de sus documentos")
    void bajaDeCuenta() throws Exception {
        mockMvc.perform(get("/api/documentos/{id}/archivo", tituloDeAna).header("Authorization", admin)).andExpect(status().isOk());
        em.flush();
        em.clear();
        bajaDeCuenta.eliminarConSusDatos(usuarioRepository.findById(idAna).orElseThrow());
        em.flush();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM acceso_documento WHERE id_documento = ?", Long.class, tituloDeAna)).isZero();
    }
}
