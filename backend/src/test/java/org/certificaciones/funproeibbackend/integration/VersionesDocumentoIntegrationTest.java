package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.infrastructure.config.DocumentosAnterioresInitializer;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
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
@DisplayName("Integración: expediente con versiones de documentos")
class VersionesDocumentoIntegrationTest {

    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager em;
    @Autowired private DocumentosAnterioresInitializer inicializador;
    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mockMvc;

    private String admin;
    private String dueno;
    private String otro;
    private Long idDueno;
    private Long idPrograma;
    private Long idRequisito;
    private Long idPostulacion;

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
        idDueno = crearUsuario("Ana");
        dueno = "Bearer " + jwtService.generarToken(idDueno, RolUsuario.POSTULANTE, Set.of(), Set.of());
        otro = "Bearer " + jwtService.generarToken(crearUsuario("Otro"), RolUsuario.POSTULANTE, Set.of(), Set.of());

        idPrograma = id(enviar(post("/api/programas"), admin, Map.of("nombre", "Taller versiones " + System.nanoTime(), "tipo", "TALLER",
                "fechaInicio", LocalDate.now().plusDays(10).toString(), "fechaFin", LocalDate.now().plusMonths(1).toString(), "cuposDisponibles", 10)));
        mockMvc.perform(patch("/api/programas/{id}/estado", idPrograma).header("Authorization", admin).param("estado", "ABIERTO"));
        idRequisito = id(enviar(post("/api/req-documentos"), admin, Map.of("idPrograma", idPrograma, "nombreDocumento", "Título profesional",
                "obligatorio", true, "tipoPermitido", "PDF")));
        idPostulacion = id(enviar(post("/api/postulaciones"), dueno, Map.of("idUsuario", idDueno, "idPrograma", idPrograma)));
    }

    private Long crearUsuario(String nombre) {
        long sufijo = System.nanoTime();
        return usuarioRepository.save(Usuario.builder().nombre(nombre).apellidoPaterno("Prueba").correo(nombre + sufijo + "@test.com")
                .contrasenaHash("x").ci("5" + (sufijo % 100000000L)).rol(RolUsuario.POSTULANTE).fechaRegistro(LocalDate.now())
                .activo(true).emailVerificado(true).identidadVerificada(true).build()).getId();
    }

    private String evaluador(Set<Permiso> permisos, Set<Long> programas) {
        Long id = usuarioRepository.findByCorreo("evaluador@funproeib.org").orElseThrow().getId();
        return "Bearer " + jwtService.generarToken(id, RolUsuario.EVALUADOR, permisos, programas);
    }

    private ResultActions enviar(AbstractMockHttpServletRequestBuilder<?> peticion, String token, Object cuerpo) throws Exception {
        return mockMvc.perform(peticion.header("Authorization", token).contentType("application/json").content(json.writeValueAsString(cuerpo)));
    }

    private Long id(ResultActions resultado) throws Exception {
        String cuerpo = resultado.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return ((Number) json.readValue(cuerpo, Map.class).get("id")).longValue();
    }

    private ResultActions subir(String token, String contenido) throws Exception {
        return mockMvc.perform(multipart("/api/documentos/subir")
                .file(new MockMultipartFile("archivo", "titulo.pdf", "application/pdf", contenido.getBytes()))
                .header("Authorization", token).param("idPostulacion", idPostulacion.toString()).param("idReqDocumento", idRequisito.toString()));
    }

    private ResultActions observar(Long id, String token, String motivo) throws Exception {
        return enviar(patch("/api/documentos/{id}/observar", id), token, Map.of("motivo", motivo));
    }

    private void estadoPostulacion(String esperado) throws Exception {
        mockMvc.perform(get("/api/postulaciones/{id}", idPostulacion).header("Authorization", dueno))
                .andExpect(jsonPath("$.estado").value(esperado));
    }

    @Test
    @DisplayName("Observar, corregir y aprobar: la versión anterior se sigue descargando y el postulante recibe el aviso")
    void recorridoCompleto() throws Exception {
        Long id = id(subir(dueno, "%PDF-1.4 uno"));
        estadoPostulacion("PENDIENTE");

        observar(id, admin, "Falta el sello").andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("OBSERVADO"));
        estadoPostulacion("INCOMPLETA");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM correo_saliente WHERE tipo = 'DOCUMENTO_OBSERVADO' AND grupo = ?",
                Long.class, "DOCUMENTO_OBSERVADO:" + id)).isEqualTo(1);

        assertThat(id(subir(dueno, "%PDF-1.4 dos"))).isEqualTo(id);
        estadoPostulacion("PENDIENTE");
        mockMvc.perform(patch("/api/documentos/{id}/aprobar", id).header("Authorization", admin)).andExpect(status().isOk());

        em.flush();
        em.clear();
        // El postulante ve el motivo, pero no quién lo revisó.
        mockMvc.perform(get("/api/documentos/postulacion/{id}", idPostulacion).header("Authorization", dueno))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].estado").value("APROBADO"))
                .andExpect(jsonPath("$[0].motivo").doesNotExist())
                .andExpect(jsonPath("$[0].versiones.length()").value(2))
                .andExpect(jsonPath("$[0].versiones[0].motivo").value("Falta el sello"))
                .andExpect(jsonPath("$[0].versiones[0].nombreAutor").value("Ana Prueba"))
                .andExpect(jsonPath("$[0].versiones[0].nombreRevisor").doesNotExist());
        mockMvc.perform(get("/api/documentos/postulacion/{id}", idPostulacion).header("Authorization", admin))
                .andExpect(jsonPath("$[0].versiones[0].nombreRevisor").value("Administrador Funproeib"));
        for (String token : new String[]{admin, dueno}) {
            mockMvc.perform(get("/api/documentos/{id}/versiones/1/archivo", id).header("Authorization", token)).andExpect(content().string("%PDF-1.4 uno"));
            mockMvc.perform(get("/api/documentos/{id}/versiones/2/archivo", id).header("Authorization", token)).andExpect(content().string("%PDF-1.4 dos"));
            mockMvc.perform(get("/api/documentos/{id}/archivo", id).header("Authorization", token)).andExpect(content().string("%PDF-1.4 dos"));
        }
        mockMvc.perform(get("/api/documentos/{id}/versiones/3/archivo", id).header("Authorization", admin)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Un documento en revisión no admite otra entrega, y observar exige motivo")
    void reglasDesdeLaApi() throws Exception {
        Long id = id(subir(dueno, "%PDF-1.4 uno"));
        subir(dueno, "%PDF-1.4 dos").andExpect(status().is(422)).andExpect(jsonPath("$.mensaje").value(containsString("en revisión")));
        observar(id, admin, "  ").andExpect(status().is(422)).andExpect(jsonPath("$.mensaje").value(containsString("motivo")));
    }

    @Test
    @DisplayName("El postulante quita su entrega sin revisar; después de observada no la borra nadie, ni un administrador")
    void quitar() throws Exception {
        Long primero = id(subir(dueno, "%PDF-1.4 uno"));
        mockMvc.perform(delete("/api/documentos/{id}", primero).header("Authorization", admin)).andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/documentos/{id}", primero).header("Authorization", dueno)).andExpect(status().isNoContent());

        Long segundo = id(subir(dueno, "%PDF-1.4 dos"));
        observar(segundo, admin, "Ilegible").andExpect(status().isOk());
        mockMvc.perform(delete("/api/documentos/{id}", segundo).header("Authorization", dueno)).andExpect(status().is(422));
        mockMvc.perform(delete("/api/documentos/{id}", segundo).header("Authorization", admin)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Otro postulante no lee, descarga ni revisa: 403 en cada ruta")
    void otroPostulante() throws Exception {
        Long id = id(subir(dueno, "%PDF-1.4 uno"));
        mockMvc.perform(get("/api/documentos/{id}/versiones/1/archivo", id).header("Authorization", otro)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documentos/expediente/{id}", idDueno).header("Authorization", otro)).andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/documentos/{id}/aprobar", id).header("Authorization", otro)).andExpect(status().isForbidden());
        subir(otro, "%PDF-1.4 intruso").andExpect(status().isForbidden());
        // Ni siquiera el dueño se aprueba a sí mismo.
        mockMvc.perform(patch("/api/documentos/{id}/aprobar", id).header("Authorization", dueno)).andExpect(status().isForbidden());
        observar(id, dueno, "x").andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("El evaluador revisa con POSTULANTES_EDITAR y solo en sus programas; con permiso de ver, solo descarga")
    void evaluadores() throws Exception {
        Long id = id(subir(dueno, "%PDF-1.4 uno"));
        String soloVer = evaluador(Set.of(Permiso.POSTULANTES_VER), Set.of(idPrograma));
        String ajeno = evaluador(Set.of(Permiso.POSTULANTES_VER, Permiso.POSTULANTES_EDITAR), Set.of(-1L));
        String asignado = evaluador(Set.of(Permiso.POSTULANTES_VER, Permiso.POSTULANTES_EDITAR), Set.of(idPrograma));

        mockMvc.perform(get("/api/documentos/{id}/versiones/1/archivo", id).header("Authorization", soloVer)).andExpect(status().isOk());
        observar(id, soloVer, "x").andExpect(status().isForbidden());

        mockMvc.perform(get("/api/documentos/{id}/versiones/1/archivo", id).header("Authorization", ajeno)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/documentos/expediente/{id}", idDueno).header("Authorization", ajeno)).andExpect(status().isForbidden());
        observar(id, ajeno, "x").andExpect(status().isForbidden());

        observar(id, asignado, "Ilegible").andExpect(status().isOk());
    }

    @Test
    @DisplayName("El expediente reúne todos los programas de la persona, recortado a los que puede ver el evaluador")
    void expediente() throws Exception {
        subir(dueno, "%PDF-1.4 uno").andExpect(status().isCreated());
        Long otroPrograma = id(enviar(post("/api/programas"), admin, Map.of("nombre", "Otro taller " + System.nanoTime(), "tipo", "TALLER",
                "fechaInicio", LocalDate.now().plusDays(10).toString(), "fechaFin", LocalDate.now().plusMonths(1).toString(), "cuposDisponibles", 10)));
        jdbc.update("INSERT INTO postulacion (id_usuario, id_programa, fecha_postulacion, estado, estado_aprovechamiento) "
                + "VALUES (?, ?, CURRENT_DATE, 'RECHAZADA', 'PENDIENTE')", idDueno, otroPrograma);
        em.flush();
        em.clear();

        mockMvc.perform(get("/api/documentos/expediente/{id}", idDueno).header("Authorization", admin))
                .andExpect(jsonPath("$.nombreCompleto").value("Ana Prueba"))
                .andExpect(jsonPath("$.postulaciones.length()").value(2))
                .andExpect(jsonPath("$.postulaciones[1].documentos[0].nombreReqDocumento").value("Título profesional"));
        mockMvc.perform(get("/api/documentos/expediente/{id}", idDueno)
                        .header("Authorization", evaluador(Set.of(Permiso.POSTULANTES_VER), Set.of(idPrograma))))
                .andExpect(jsonPath("$.postulaciones.length()").value(1))
                .andExpect(jsonPath("$.postulaciones[0].idPostulacion").value(idPostulacion));
    }

    @Test
    @DisplayName("Lo cargado antes pasa a versión 1 sin tocar archivos; los repetidos se unen y repetir no duplica")
    void documentosAnteriores() throws Exception {
        jdbc.execute("ALTER TABLE documento ADD COLUMN IF NOT EXISTS verificado BOOLEAN");
        jdbc.execute("DROP INDEX IF EXISTS uk_documento_requisito");
        jdbc.execute("ALTER TABLE correo_saliente DROP CONSTRAINT IF EXISTS correo_saliente_tipo_check");
        jdbc.execute("ALTER TABLE correo_saliente ADD CONSTRAINT correo_saliente_tipo_check CHECK (tipo IN ('RECORDATORIO')) NOT VALID");
        Files.createDirectories(carpetaSubidas.resolve("viejo"));
        Files.writeString(carpetaSubidas.resolve("viejo/a__uno.pdf"), "archivo uno");
        Files.writeString(carpetaSubidas.resolve("viejo/b__dos.pdf"), "archivo dos");
        String alta = "INSERT INTO documento (id_postulacion, id_req_doc, ruta_archivo, tipo, fecha_carga, verificado) "
                + "VALUES (?, ?, ?, 'PDF', DATE '2026-01-15', ?) RETURNING id_documento";
        jdbc.queryForObject(alta, Long.class, idPostulacion, idRequisito, "viejo/a__uno.pdf", false);
        Long ultimo = jdbc.queryForObject(alta, Long.class, idPostulacion, idRequisito, "viejo/b__dos.pdf", true);

        inicializador.run();
        inicializador.run();

        mockMvc.perform(get("/api/documentos/postulacion/{id}", idPostulacion).header("Authorization", admin))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ultimo))
                .andExpect(jsonPath("$[0].estado").value("APROBADO"))
                .andExpect(jsonPath("$[0].versiones.length()").value(2))
                .andExpect(jsonPath("$[0].versiones[0].estado").value("PENDIENTE"))
                .andExpect(jsonPath("$[0].versiones[0].nombreAutor").doesNotExist());
        mockMvc.perform(get("/api/documentos/{id}/versiones/1/archivo", ultimo).header("Authorization", admin)).andExpect(content().string("archivo uno"));
        mockMvc.perform(get("/api/documentos/{id}/versiones/2/archivo", ultimo).header("Authorization", admin)).andExpect(content().string("archivo dos"));
        // Sin esto, el aviso (y la observación completa) fallaría en una base que ya existía.
        observar(ultimo, admin, "Vencido").andExpect(status().isOk());
        em.flush();
    }
}
