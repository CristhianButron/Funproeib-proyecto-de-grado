package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.certificaciones.funproeibbackend.domain.model.PreguntaPostulacion;
import org.certificaciones.funproeibbackend.domain.model.ReqDocumento;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.PreguntaPostulacionRepository;
import org.certificaciones.funproeibbackend.domain.repository.ReqDocumentoRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: crear una nueva edición a partir de un programa")
class NuevaEdicionIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PreguntaPostulacionRepository preguntaRepository;
    @Autowired private ReqDocumentoRepository reqDocumentoRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JwtService jwtService;

    private String tokenAdmin;
    private String tokenPostulante;
    private Long idOrigen;
    private final String nombre = "Diplomado copia " + System.nanoTime();

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
        Usuario admin = usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow();
        tokenAdmin = "Bearer " + jwtService.generarToken(admin.getId(), admin.getRol(), Set.of(), Set.of());
        long sufijo = System.nanoTime();
        Long idUsuario = usuarioRepository.save(Usuario.builder()
                .nombre("Postulante").apellidoPaterno("Edicion")
                .correo("edicion." + sufijo + "@test.com").contrasenaHash("x").ci("6" + (sufijo % 100000000L))
                .rol(RolUsuario.POSTULANTE).fechaRegistro(LocalDate.now())
                .activo(true).emailVerificado(true).identidadVerificada(true).build()).getId();
        tokenPostulante = "Bearer " + jwtService.generarToken(idUsuario, RolUsuario.POSTULANTE, Set.of(), Set.of());

        // Original completo, abierto y con una postulación.
        idOrigen = id(enviar(post("/api/programas"), tokenAdmin, datosOriginales("Contenido original")).andExpect(status().isCreated()));
        enviar(post("/api/req-documentos"), tokenAdmin, Map.of("idPrograma", idOrigen, "nombreDocumento", "Título", "descripcion", "Legalizado",
                "obligatorio", false, "tipoPermitido", "PDF")).andExpect(status().isCreated());
        Long tiene = id(enviar(post("/api/preguntas"), tokenAdmin, Map.of("idPrograma", idOrigen, "enunciado", "¿Tienes experiencia?",
                "tipo", "BOOLEANO")).andExpect(status().isCreated()));
        enviar(post("/api/preguntas"), tokenAdmin, Map.of("idPrograma", idOrigen, "enunciado", "¿Cuántos años?", "tipo", "NUMERO",
                "minimo", "1", "maximo", "50", "idPreguntaCondicion", tiene, "valorCondicion", "SI")).andExpect(status().isCreated());
        enviar(post("/api/preguntas"), tokenAdmin, Map.of("idPrograma", idOrigen, "enunciado", "Área", "tipo", "SELECCION_UNICA",
                "opciones", List.of("Educación", "Salud"), "obligatoria", false)).andExpect(status().isCreated());
        mockMvc.perform(patch("/api/programas/{id}/estado", idOrigen).header("Authorization", tokenAdmin).param("estado", "ABIERTO"))
                .andExpect(status().isOk());
        enviar(post("/api/postulaciones"), tokenPostulante, Map.of("idUsuario", idUsuario, "idPrograma", idOrigen)).andExpect(status().isCreated());
        recargar();
    }

    private Map<String, Object> datosOriginales(String descripcion) {
        return new HashMap<>(Map.of("nombre", nombre, "tipo", "DIPLOMADO", "edicion", "2026",
                "fechaInicio", LocalDate.now().plusDays(10).toString(), "fechaFin", LocalDate.now().plusMonths(1).toString(),
                "cuposDisponibles", 10, "descripcion", descripcion, "modulos", List.of(Map.of("nombre", "Módulo A"), Map.of("nombre", "Módulo B"))));
    }

    private Map<String, Object> edicion(String edicion) {
        return new HashMap<>(Map.of("edicion", edicion, "fechaInicio", LocalDate.now().plusYears(1).toString(),
                "fechaFin", LocalDate.now().plusYears(1).plusMonths(2).toString(), "cuposDisponibles", 25));
    }

    private ResultActions copiar(String token, Map<String, ?> cuerpo) throws Exception {
        return enviar(post("/api/programas/{id}/nueva-edicion", idOrigen), token, cuerpo);
    }

    private ResultActions enviar(MockHttpServletRequestBuilder peticion, String token, Map<String, ?> cuerpo) throws Exception {
        return mockMvc.perform(peticion.header("Authorization", token).contentType("application/json")
                .content(objectMapper.writeValueAsString(cuerpo)));
    }

    private Long id(ResultActions r) throws Exception {
        return ((Number) objectMapper.readValue(r.andReturn().getResponse().getContentAsString(), Map.class).get("id")).longValue();
    }

    // Obliga a leer de la base lo que de verdad se guardó.
    private void recargar() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("Copia la configuración en borrador, sin postulaciones, y recuerda de dónde salió")
    void copiaLaConfiguracion() throws Exception {
        Long idCopia = id(copiar(tokenAdmin, edicion(" 2027 ")).andExpect(status().isCreated()));
        recargar();

        mockMvc.perform(get("/api/programas/{id}", idCopia))
                .andExpect(jsonPath("$.nombre", is(nombre))).andExpect(jsonPath("$.tipo", is("DIPLOMADO")))
                .andExpect(jsonPath("$.edicion", is("2027"))).andExpect(jsonPath("$.cuposDisponibles", is(25)))
                .andExpect(jsonPath("$.fechaInicio", is(LocalDate.now().plusYears(1).toString())))
                .andExpect(jsonPath("$.estado", is("BORRADOR")))
                .andExpect(jsonPath("$.descripcion", is("Contenido original")))
                .andExpect(jsonPath("$.modulos[*].nombre", is(List.of("Módulo A", "Módulo B"))))
                .andExpect(jsonPath("$.totalPostulantes", is(0)))
                .andExpect(jsonPath("$.idProgramaOrigen", is(idOrigen.intValue())))
                .andExpect(jsonPath("$.edicionOrigen", is("2026")));

        assertThat(reqDocumentoRepository.findByProgramaId(idCopia)).singleElement().satisfies(r -> {
            assertThat(r.getNombreDocumento()).isEqualTo("Título");
            assertThat(r.getDescripcion()).isEqualTo("Legalizado");
            assertThat(r.getObligatorio()).isFalse();
            assertThat(r.getTipoPermitido()).hasToString("PDF");
        });

        List<PreguntaPostulacion> preguntas = preguntaRepository.findByProgramaIdOrderByOrdenAsc(idCopia);
        assertThat(preguntas).extracting(PreguntaPostulacion::getEnunciado)
                .containsExactlyInAnyOrder("¿Tienes experiencia?", "¿Cuántos años?", "Área");
        PreguntaPostulacion anios = preguntas.stream().filter(p -> p.getEnunciado().equals("¿Cuántos años?")).findFirst().orElseThrow();
        assertThat(anios.getMinimo()).isEqualTo("1");
        assertThat(anios.getMaximo()).isEqualTo("50");
        assertThat(anios.getValorCondicion()).isEqualTo("SI");
        assertThat(anios.getCondicion().getPrograma().getId()).isEqualTo(idCopia);
        PreguntaPostulacion area = preguntas.stream().filter(p -> p.getEnunciado().equals("Área")).findFirst().orElseThrow();
        assertThat(area.getOpciones()).containsExactly("Educación", "Salud");
        assertThat(area.getObligatoria()).isFalse();
    }

    @Test
    @DisplayName("Cambiar o quitar cosas en la copia no modifica el original")
    void laCopiaEsIndependiente() throws Exception {
        Long idCopia = id(copiar(tokenAdmin, edicion("2027")).andExpect(status().isCreated()));
        recargar();

        Map<String, Object> cambios = datosOriginales("Contenido nuevo");
        cambios.put("edicion", "2027");
        cambios.put("modulos", List.of(Map.of("nombre", "Módulo C")));
        enviar(put("/api/programas/{id}", idCopia), tokenAdmin, cambios).andExpect(status().isOk());
        ReqDocumento requisito = reqDocumentoRepository.findByProgramaId(idCopia).get(0);
        mockMvc.perform(delete("/api/req-documentos/{id}", requisito.getId()).header("Authorization", tokenAdmin)).andExpect(status().is2xxSuccessful());
        Long area = preguntaRepository.findByProgramaIdOrderByOrdenAsc(idCopia).stream()
                .filter(p -> p.getEnunciado().equals("Área")).findFirst().orElseThrow().getId();
        mockMvc.perform(delete("/api/preguntas/{id}", area).header("Authorization", tokenAdmin)).andExpect(status().is2xxSuccessful());
        recargar();

        mockMvc.perform(get("/api/programas/{id}", idOrigen))
                .andExpect(jsonPath("$.edicion", is("2026"))).andExpect(jsonPath("$.estado", is("ABIERTO")))
                .andExpect(jsonPath("$.descripcion", is("Contenido original")))
                .andExpect(jsonPath("$.modulos[*].nombre", is(List.of("Módulo A", "Módulo B"))))
                .andExpect(jsonPath("$.totalPostulantes", is(1)));
        assertThat(reqDocumentoRepository.findByProgramaId(idOrigen)).hasSize(1);
        assertThat(preguntaRepository.findByProgramaIdOrderByOrdenAsc(idOrigen)).hasSize(3);
    }

    @Test
    @DisplayName("Rechaza una edición repetida, datos inválidos y a quien no puede editar programas")
    void rechazos() throws Exception {
        copiar(tokenAdmin, edicion("2026")).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje", containsString("Ya existe la edición 2026")));
        copiar(tokenAdmin, edicion(" ")).andExpect(status().isBadRequest());
        Map<String, Object> sinCupos = edicion("2027");
        sinCupos.put("cuposDisponibles", 0);
        copiar(tokenAdmin, sinCupos).andExpect(status().isBadRequest());
        Map<String, Object> alReves = edicion("2027");
        alReves.put("fechaFin", LocalDate.now().plusDays(1).toString());
        copiar(tokenAdmin, alReves).andExpect(status().isUnprocessableEntity());
        copiar(tokenPostulante, edicion("2027")).andExpect(status().isForbidden());
    }
}
