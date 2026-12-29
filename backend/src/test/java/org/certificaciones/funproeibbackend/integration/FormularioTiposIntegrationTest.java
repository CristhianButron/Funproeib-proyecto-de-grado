package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: formularios con tipos de respuesta, validados en el servidor")
class FormularioTiposIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JwtService jwtService;

    private String tokenAdmin;
    private String tokenPostulante;
    private Long idUsuario;
    private Long idPrograma;
    private Long idPostulacion;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
        Usuario admin = usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow();
        tokenAdmin = "Bearer " + jwtService.generarToken(admin.getId(), admin.getRol(), Set.of(), Set.of());
        long sufijo = System.nanoTime();
        idUsuario = usuarioRepository.save(Usuario.builder()
                .nombre("Postulante").apellidoPaterno("Formulario")
                .correo("formulario." + sufijo + "@test.com").contrasenaHash("x").ci("5" + (sufijo % 100000000L))
                .rol(RolUsuario.POSTULANTE).fechaRegistro(LocalDate.now())
                .activo(true).emailVerificado(true).identidadVerificada(true).build()).getId();
        tokenPostulante = "Bearer " + jwtService.generarToken(idUsuario, RolUsuario.POSTULANTE, Set.of(), Set.of());

        idPrograma = id(enviar("/api/programas", tokenAdmin, Map.of("nombre", "Taller formulario " + sufijo, "tipo", "TALLER",
                "fechaInicio", LocalDate.now().plusDays(10).toString(), "fechaFin", LocalDate.now().plusMonths(1).toString(),
                "cuposDisponibles", 10)).andExpect(status().isCreated()));
        mockMvc.perform(patch("/api/programas/{id}/estado", idPrograma).header("Authorization", tokenAdmin).param("estado", "ABIERTO"))
                .andExpect(status().isOk());
    }

    private void postular() throws Exception {
        idPostulacion = id(enviar("/api/postulaciones", tokenPostulante, Map.of("idUsuario", idUsuario, "idPrograma", idPrograma))
                .andExpect(status().isCreated()));
    }

    private ResultActions enviar(String ruta, String token, Map<String, ?> cuerpo) throws Exception {
        return mockMvc.perform(post(ruta).header("Authorization", token).contentType("application/json")
                .content(objectMapper.writeValueAsString(cuerpo)));
    }

    private Long id(ResultActions r) throws Exception {
        return ((Number) objectMapper.readValue(r.andReturn().getResponse().getContentAsString(), Map.class).get("id")).longValue();
    }

    private ResultActions preguntar(String enunciado, Map<String, ?> extra) throws Exception {
        Map<String, Object> cuerpo = new HashMap<>(extra);
        cuerpo.put("idPrograma", idPrograma);
        cuerpo.put("enunciado", enunciado);
        return enviar("/api/preguntas", tokenAdmin, cuerpo);
    }

    private ResultActions responder(Long idPregunta, String valor) throws Exception {
        return enviar("/api/respuestas", tokenPostulante, Map.of("idPostulacion", idPostulacion, "idPregunta", idPregunta, "respuesta", valor));
    }

    private void verificarEstado(String estado) throws Exception {
        mockMvc.perform(get("/api/postulaciones/{id}", idPostulacion).header("Authorization", tokenPostulante))
                .andExpect(jsonPath("$.estado", is(estado)));
    }

    @Test
    @DisplayName("Un programa con los seis tipos: acepta lo válido, rechaza lo inválido y completa la postulación")
    void seisTipos() throws Exception {
        Long texto = id(preguntar("¿Por qué postulas?", Map.of()).andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo", is("TEXTO"))).andExpect(jsonPath("$.obligatoria", is(true))));
        Long numero = id(preguntar("Años de experiencia", Map.of("tipo", "NUMERO", "minimo", "0", "maximo", "60")).andExpect(status().isCreated()));
        Long fecha = id(preguntar("Fecha de titulación", Map.of("tipo", "FECHA", "maximo", "2026-12-31")).andExpect(status().isCreated()));
        Long siNo = id(preguntar("¿Trabajas?", Map.of("tipo", "BOOLEANO")).andExpect(status().isCreated()));
        Long unica = id(preguntar("Área", Map.of("tipo", "SELECCION_UNICA", "opciones", List.of("Educación", "Salud"))).andExpect(status().isCreated()));
        Long multiple = id(preguntar("Lenguas", Map.of("tipo", "SELECCION_MULTIPLE", "opciones", List.of("Quechua", "Aymara", "Guaraní")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.opciones", hasSize(3))));
        postular();

        for (var invalida : Map.of(texto, " ", numero, "61", fecha, "31/12/2020", siNo, "tal vez", unica, "Deporte", multiple, "Quechua\nInglés").entrySet()) {
            responder(invalida.getKey(), invalida.getValue()).andExpect(status().isUnprocessableEntity());
        }
        mockMvc.perform(get("/api/respuestas/postulacion/{id}", idPostulacion).header("Authorization", tokenPostulante))
                .andExpect(jsonPath("$", hasSize(0)));

        responder(texto, "Me interesa").andExpect(status().isCreated());
        responder(numero, "3,50").andExpect(status().isCreated()).andExpect(jsonPath("$.respuesta", is("3.5")));
        responder(fecha, "2020-02-29").andExpect(status().isCreated());
        responder(siNo, "SI").andExpect(status().isCreated());
        responder(unica, "Salud").andExpect(status().isCreated());
        verificarEstado("INCOMPLETA");
        responder(multiple, "Guaraní\nQuechua").andExpect(status().isCreated())
                .andExpect(jsonPath("$.respuesta", is("Quechua\nGuaraní"))).andExpect(jsonPath("$.tipo", is("SELECCION_MULTIPLE")));
        verificarEstado("PENDIENTE");
    }

    @Test
    @DisplayName("La experiencia laboral solo se exige y se acepta si se respondió que existe")
    void condicional() throws Exception {
        Long tiene = id(preguntar("¿Tienes experiencia?", Map.of("tipo", "BOOLEANO")).andExpect(status().isCreated()));
        Long anios = id(preguntar("¿Cuántos años?", Map.of("tipo", "NUMERO", "idPreguntaCondicion", tiene, "valorCondicion", "SI"))
                .andExpect(status().isCreated()));
        postular();

        responder(anios, "5").andExpect(status().isUnprocessableEntity());
        responder(tiene, "NO").andExpect(status().isCreated());
        verificarEstado("PENDIENTE");
        responder(tiene, "SI").andExpect(status().isCreated());
        verificarEstado("INCOMPLETA");
        responder(anios, "5").andExpect(status().isCreated());
        verificarEstado("PENDIENTE");

        // Una pregunta en uso no se elimina: se perderían respuestas de postulantes.
        mockMvc.perform(delete("/api/preguntas/{id}", anios).header("Authorization", tokenAdmin))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.mensaje", containsString("respondieron")));
    }

    @Test
    @DisplayName("Rechaza una pregunta mal configurada o con un tipo que no existe")
    void configuracionInvalida() throws Exception {
        preguntar("Sin opciones", Map.of("tipo", "SELECCION_UNICA")).andExpect(status().isUnprocessableEntity());
        preguntar("Rango al revés", Map.of("tipo", "NUMERO", "minimo", "5", "maximo", "1")).andExpect(status().isUnprocessableEntity());
        preguntar("Tipo inventado", Map.of("tipo", "COLOR")).andExpect(status().isBadRequest());
    }
}
