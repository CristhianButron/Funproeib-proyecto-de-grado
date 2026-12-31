package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.certificaciones.funproeibbackend.domain.model.*;
import org.certificaciones.funproeibbackend.domain.model.enums.*;
import org.certificaciones.funproeibbackend.domain.repository.*;
import org.certificaciones.funproeibbackend.infrastructure.security.JwtService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: reportes configurables, plantillas y permisos")
class ReportesIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    private MockMvc mockMvc;
    private final ObjectMapper json = new ObjectMapper();

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ProgramaRepository programaRepository;
    @Autowired private PostulacionRepository postulacionRepository;
    @Autowired private EvaluacionRepository evaluacionRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entityManager;
    @Autowired private JwtService jwtService;

    private Usuario cuentaAdmin;
    private String admin;
    private String evaluador;
    private String otroEvaluador;
    private Long idPrograma;
    private int secuencia;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
        cuentaAdmin = usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow();
        admin = token(cuentaAdmin.getId(), RolUsuario.ADMIN, Set.of(), Set.of());
        idPrograma = programa("Taller A").getId();
        programa("Taller B");
        evaluador = token(persona(Genero.OTRO, RolUsuario.EVALUADOR).getId(), RolUsuario.EVALUADOR, Set.of(Permiso.REPORTES_VER), Set.of(idPrograma));
        otroEvaluador = token(persona(Genero.OTRO, RolUsuario.EVALUADOR).getId(), RolUsuario.EVALUADOR,
                Set.of(Permiso.REPORTES_VER, Permiso.EVALUACIONES_VER), Set.of());
    }

    private String token(Long id, RolUsuario rol, Set<Permiso> permisos, Set<Long> programas) {
        return "Bearer " + jwtService.generarToken(id, rol, permisos, programas);
    }

    private Usuario persona(Genero genero, RolUsuario rol) {
        String unico = System.nanoTime() + "" + secuencia++;
        return usuarioRepository.save(Usuario.builder().nombre("Persona").apellidoPaterno("Reporte").correo("reporte." + unico + "@test.com")
                .contrasenaHash("x").ci("8" + unico.substring(unico.length() - 9)).genero(genero).rol(rol).fechaRegistro(LocalDate.now())
                .activo(true).emailVerificado(true).identidadVerificada(true).build());
    }

    // Finalizado, con dos mujeres (90 y 70 puntos) y un hombre sin evaluación.
    private Programa programa(String nombre) {
        Programa p = programaRepository.save(Programa.builder().nombre(nombre).tipo(TipoPrograma.TALLER).edicion("R").cuposDisponibles(9)
                .fechaInicio(LocalDate.of(2001, 1, 1)).fechaFin(LocalDate.of(2001, 6, 1)).estado(EstadoPrograma.CERRADO).build());
        for (BigDecimal puntaje : List.of(BigDecimal.valueOf(90), BigDecimal.valueOf(70), BigDecimal.ZERO)) {
            boolean evaluada = puntaje.signum() > 0;
            Postulacion po = postulacionRepository.save(Postulacion.builder().usuario(persona(evaluada ? Genero.FEMENINO : Genero.MASCULINO, RolUsuario.POSTULANTE))
                    .programa(p).fechaPostulacion(LocalDate.of(2000, 12, 1)).estado(EstadoPostulacion.ACEPTADA).build());
            if (evaluada) {
                evaluacionRepository.save(Evaluacion.builder().postulacion(po).evaluador(cuentaAdmin).fechaEvaluacion(LocalDate.of(2001, 1, 1)).puntajeTotal(puntaje).build());
            }
        }
        return p;
    }

    private ResultActions enviar(MockHttpServletRequestBuilder peticion, String token, Object cuerpo) throws Exception {
        return mockMvc.perform(peticion.header("Authorization", token).contentType("application/json").content(json.writeValueAsString(cuerpo)));
    }

    private static Map<String, Object> resumen(String agrupacion, String... indicadores) {
        return Map.of("filtro", Map.of("fechaDesde", "2001-06-01", "fechaHasta", "2001-06-01"), "agrupaciones", List.of(agrupacion), "indicadores", indicadores);
    }

    private Long id(ResultActions r) throws Exception {
        return ((Number) json.readValue(r.andReturn().getResponse().getContentAsString(), Map.class).get("id")).longValue();
    }

    @Test
    @DisplayName("Dos reportes distintos sin tocar el código, con totales iguales a los de la base")
    void dosReportes() throws Exception {
        entityManager.flush();
        int enBase = jdbc.queryForObject("SELECT count(*) FROM postulacion p JOIN programa g USING (id_programa) "
                + "WHERE p.estado = 'ACEPTADA' AND g.fecha_fin = DATE '2001-06-01'", Integer.class);

        enviar(post("/api/reportes/generar"), admin, resumen("PROGRAMA", "CANTIDAD", "PROMEDIO_PUNTAJE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total", is(enBase))).andExpect(jsonPath("$.totales[1]", is(enBase)))
                .andExpect(jsonPath("$.filas[0]", contains("Taller A (R)", 3, 80.0)));
        enviar(post("/api/reportes/generar"), admin, resumen("GENERO", "CANTIDAD", "PORCENTAJE")).andExpect(status().isOk())
                .andExpect(jsonPath("$.filas", contains(contains("Femenino", 4, 66.7), contains("Masculino", 2, 33.3))))
                .andExpect(jsonPath("$.totales[1]", is(enBase)));
        enviar(post("/api/reportes/generar"), admin, Map.of("filtro", Map.of("idPrograma", idPrograma, "genero", "MASCULINO"), "columnas", List.of("GENERO", "FECHA_FIN")))
                .andExpect(jsonPath("$.filas", contains(contains("Masculino", "2001-06-01"))));
    }

    @Test
    @DisplayName("El evaluador ve solo sus programas y, sin permiso de evaluaciones, no ve puntajes")
    void permisosDelEvaluador() throws Exception {
        enviar(post("/api/reportes/generar"), evaluador, resumen("PROGRAMA", "CANTIDAD"))
                .andExpect(jsonPath("$.total", is(3))).andExpect(jsonPath("$.filas", hasSize(1)));
        enviar(post("/api/reportes/generar"), evaluador, resumen("PROGRAMA", "PROMEDIO_PUNTAJE")).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(get("/api/reportes/opciones").header("Authorization", evaluador))
                .andExpect(jsonPath("$.columnas[*].clave", not(hasItem("PUNTAJE")))).andExpect(jsonPath("$.indicadores[*].clave", not(hasItem("PROMEDIO_PUNTAJE"))));
        mockMvc.perform(get("/api/reportes/opciones").header("Authorization", otroEvaluador))
                .andExpect(jsonPath("$.columnas[*].clave", hasItem("PUNTAJE")));
        String postulante = token(cuentaAdmin.getId(), RolUsuario.POSTULANTE, Set.of(), Set.of());
        enviar(post("/api/reportes/generar"), postulante, resumen("PROGRAMA", "CANTIDAD")).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reportes/guardados").header("Authorization", postulante)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Guarda, reutiliza, edita y elimina; lo privado no se ve y lo compartido solo lo cambia su autor o un administrador")
    void plantillas() throws Exception {
        Map<String, Object> configuracion = resumen("GENERO", "CANTIDAD", "PORCENTAJE");
        Long id = id(enviar(post("/api/reportes/guardados"), evaluador, Map.of("nombre", " Mío ", "compartido", false, "configuracion", configuracion))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.nombre", is("Mío"))));
        entityManager.flush();
        entityManager.clear();

        String propio = "$[?(@.id == " + id + ")]";
        mockMvc.perform(get("/api/reportes/guardados").header("Authorization", evaluador)).andExpect(jsonPath(propio, hasSize(1)))
                .andExpect(jsonPath(propio + ".configuracion.filtro.fechaDesde", contains("2001-06-01")))
                .andExpect(jsonPath(propio + ".configuracion.indicadores[*]", contains("CANTIDAD", "PORCENTAJE")));
        mockMvc.perform(get("/api/reportes/guardados").header("Authorization", otroEvaluador)).andExpect(jsonPath(propio, hasSize(0)));
        mockMvc.perform(delete("/api/reportes/guardados/{id}", id).header("Authorization", otroEvaluador)).andExpect(status().isNotFound());

        Map<String, Object> compartido = Map.of("nombre", "Para todos", "compartido", true, "configuracion", configuracion);
        enviar(put("/api/reportes/guardados/{id}", id), evaluador, compartido).andExpect(status().isOk());
        mockMvc.perform(get("/api/reportes/guardados").header("Authorization", otroEvaluador)).andExpect(jsonPath(propio + ".puedeModificarse", contains(false)));
        enviar(put("/api/reportes/guardados/{id}", id), otroEvaluador, compartido).andExpect(status().isUnprocessableEntity());
        mockMvc.perform(delete("/api/reportes/guardados/{id}", id).header("Authorization", admin)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/reportes/guardados").header("Authorization", evaluador)).andExpect(jsonPath(propio, hasSize(0)));
    }

    @Test
    @DisplayName("Rechaza un reporte vacío, sin nombre o con una columna que no está autorizada")
    void invalidos() throws Exception {
        enviar(post("/api/reportes/generar"), admin, Map.of()).andExpect(status().isUnprocessableEntity());
        enviar(post("/api/reportes/generar"), admin, Map.of("columnas", List.of("CONTRASENA"))).andExpect(status().isBadRequest());
        enviar(post("/api/reportes/guardados"), admin, Map.of("nombre", " ", "compartido", false, "configuracion", resumen("PAIS", "CANTIDAD")))
                .andExpect(status().isBadRequest());
        enviar(post("/api/reportes/guardados"), admin, Map.of("nombre", "Sin nada", "compartido", false)).andExpect(status().isBadRequest());
    }
}
