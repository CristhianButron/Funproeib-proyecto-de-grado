package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.certificaciones.funproeibbackend.application.usuarios.service.BajaDeCuentaService;
import org.certificaciones.funproeibbackend.domain.model.Postulacion;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.*;
import org.certificaciones.funproeibbackend.domain.repository.*;
import org.certificaciones.funproeibbackend.infrastructure.config.ModulosAnterioresInitializer;
import org.certificaciones.funproeibbackend.infrastructure.security.JwtService;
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

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: seguimiento por módulo del beneficiario")
class SeguimientoIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ProgramaRepository programaRepository;
    @Autowired private PostulacionRepository postulacionRepository;
    @Autowired private AvanceModuloRepository avanceRepository;
    @Autowired private BajaDeCuentaService bajaDeCuentaService;
    @Autowired private ModulosAnterioresInitializer modulosAnteriores;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entityManager;
    @Autowired private JwtService jwtService;

    private String admin;
    private String beneficiario;
    private Usuario persona;
    private Long idPrograma;
    private Long idPostulacion;
    private List<Integer> modulos;

    @BeforeEach
    void setUp() throws Exception {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
        Usuario cuentaAdmin = usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow();
        admin = "Bearer " + jwtService.generarToken(cuentaAdmin.getId(), cuentaAdmin.getRol(), Set.of(), Set.of());
        long sufijo = System.nanoTime();
        persona = usuarioRepository.save(Usuario.builder()
                .nombre("Beneficiaria").apellidoPaterno("Seguimiento")
                .correo("seguimiento." + sufijo + "@test.com").contrasenaHash("x").ci("7" + (sufijo % 100000000L))
                .rol(RolUsuario.POSTULANTE).fechaRegistro(LocalDate.now())
                .activo(true).emailVerificado(true).identidadVerificada(true).build());
        beneficiario = "Bearer " + jwtService.generarToken(persona.getId(), RolUsuario.POSTULANTE, Set.of(), Set.of());

        Map<?, ?> programa = leer(enviar(post("/api/programas"), admin, programa(nombres("Uno", "Dos", "Tres"))).andExpect(status().isCreated()));
        idPrograma = ((Number) programa.get("id")).longValue();
        modulos = ids(programa);
        idPostulacion = aceptada(idPrograma);
        recargar();
    }

    private Long aceptada(Long programa) {
        return postulacionRepository.save(Postulacion.builder().usuario(persona).programa(programaRepository.findById(programa).orElseThrow())
                .fechaPostulacion(LocalDate.now()).estado(EstadoPostulacion.ACEPTADA).build()).getId();
    }

    private static List<Map<String, ?>> nombres(String... nombres) {
        return Arrays.stream(nombres).<Map<String, ?>>map(n -> Map.of("nombre", n)).toList();
    }

    private Map<String, Object> programa(List<Map<String, ?>> modulos) {
        return Map.of("nombre", "Curso seguimiento", "tipo", "CURSO", "edicion", "2026", "fechaInicio", LocalDate.now().toString(),
                "fechaFin", LocalDate.now().plusMonths(3).toString(), "cuposDisponibles", 10, "modulos", modulos);
    }

    private ResultActions enviar(MockHttpServletRequestBuilder peticion, String token, Object cuerpo) throws Exception {
        return mockMvc.perform(peticion.header("Authorization", token).contentType("application/json").content(objectMapper.writeValueAsString(cuerpo)));
    }

    private ResultActions registrar(int modulo, Map<String, ?> cuerpo) throws Exception {
        return enviar(put("/api/seguimiento/postulacion/{p}/modulo/{m}", idPostulacion, modulo), admin, cuerpo);
    }

    private ResultActions guardarModulos(List<Map<String, ?>> lista) throws Exception {
        return enviar(put("/api/programas/{id}", idPrograma), admin, programa(lista));
    }

    private Map<?, ?> leer(ResultActions r) throws Exception {
        return objectMapper.readValue(r.andReturn().getResponse().getContentAsString(), Map.class);
    }

    @SuppressWarnings("unchecked")
    private static List<Integer> ids(Map<?, ?> programa) {
        return ((List<Map<String, Object>>) programa.get("modulos")).stream().map(m -> (Integer) m.get("id")).toList();
    }

    private void recargar() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("Registra estado, nota, evidencia, responsable y fecha, y consolida el avance")
    void registraYConsolida() throws Exception {
        mockMvc.perform(get("/api/seguimiento/postulacion/{p}", idPostulacion).header("Authorization", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.resumen.porcentaje", is(0))).andExpect(jsonPath("$.resumen.sinInformacion", is(3)))
                .andExpect(jsonPath("$.resumen.reprobados", is(0)))
                .andExpect(jsonPath("$.modulos[*].nombre", contains("Uno", "Dos", "Tres")))
                .andExpect(jsonPath("$.modulos[0].estado", is("SIN_INFORMACION")));

        registrar(modulos.get(0), Map.of("estado", "APROBADO", "nota", 85.5, "evidencia", "Acta 12")).andExpect(status().isOk());
        registrar(modulos.get(1), Map.of("estado", "EN_CURSO")).andExpect(status().isOk());
        // Corregir el mismo módulo actualiza su registro, no crea otro.
        registrar(modulos.get(1), Map.of("estado", "REPROBADO", "nota", 40)).andExpect(status().isOk());
        recargar();

        mockMvc.perform(get("/api/seguimiento/postulacion/{p}", idPostulacion).header("Authorization", admin))
                .andExpect(jsonPath("$.resumen.porcentaje", is(33))).andExpect(jsonPath("$.resumen.aprobados", is(1)))
                .andExpect(jsonPath("$.resumen.reprobados", is(1))).andExpect(jsonPath("$.resumen.sinInformacion", is(1)))
                .andExpect(jsonPath("$.modulos[0].nota", is(85.5))).andExpect(jsonPath("$.modulos[0].evidencia", is("Acta 12")))
                .andExpect(jsonPath("$.modulos[0].responsable", containsString("Administrador"))).andExpect(jsonPath("$.modulos[0].fecha", notNullValue()));
        assertThat(avanceRepository.findByPostulacionId(idPostulacion)).hasSize(2);
        mockMvc.perform(get("/api/seguimiento/programa/{p}", idPrograma).header("Authorization", admin))
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].resumen.porcentaje", is(33)));
    }

    @Test
    @DisplayName("Rechaza datos inválidos y a quien no gestiona beneficiarios, aunque sea el propio beneficiario")
    void rechazos() throws Exception {
        registrar(modulos.get(0), Map.of("estado", "APROBADO")).andExpect(status().isUnprocessableEntity());
        registrar(modulos.get(0), Map.of("estado", "APROBADO", "nota", 101)).andExpect(status().isUnprocessableEntity());
        registrar(modulos.get(0), Map.of("estado", "APROBADO", "nota", 80.555)).andExpect(status().isBadRequest());
        registrar(modulos.get(0), Map.of()).andExpect(status().isBadRequest());
        registrar(999999999, Map.of("estado", "EN_CURSO")).andExpect(status().isNotFound());
        enviar(put("/api/seguimiento/postulacion/{p}/modulo/{m}", idPostulacion, modulos.get(0)), beneficiario, Map.of("estado", "EN_CURSO"))
                .andExpect(status().isForbidden());
        for (String ruta : List.of("/postulacion/" + idPostulacion, "/programa/" + idPrograma, "/usuario/" + persona.getId())) {
            mockMvc.perform(get("/api/seguimiento" + ruta).header("Authorization", beneficiario)).andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("Renombrar y reordenar conserva el avance; un módulo con avance no se puede quitar")
    void editarModulosConservaElAvance() throws Exception {
        registrar(modulos.get(0), Map.of("estado", "APROBADO", "nota", 90)).andExpect(status().isOk());
        recargar();

        guardarModulos(List.of(Map.of("id", modulos.get(1), "nombre", "Dos"), Map.of("nombre", "Nuevo")))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.mensaje", containsString("ya tiene avance")));
        entityManager.clear();

        Map<?, ?> guardado = leer(guardarModulos(List.of(Map.of("id", modulos.get(1), "nombre", "Dos"), Map.of("nombre", "Nuevo"),
                Map.of("id", modulos.get(0), "nombre", "Uno corregido"))).andExpect(status().isOk()));
        assertThat(ids(guardado)).doesNotContainNull().hasSize(3);
        recargar();

        mockMvc.perform(get("/api/seguimiento/postulacion/{p}", idPostulacion).header("Authorization", admin))
                .andExpect(jsonPath("$.modulos[*].nombre", contains("Dos", "Nuevo", "Uno corregido")))
                .andExpect(jsonPath("$.modulos[2].estado", is("APROBADO")));
        guardarModulos(List.of(Map.of("id", 999999999, "nombre", "Ajeno"))).andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("La trayectoria reúne solo los programas donde fue aceptada, del más reciente al más antiguo")
    void trayectoria() throws Exception {
        Programa anterior = Programa.builder().nombre("Taller anterior").tipo(TipoPrograma.TALLER).edicion("2024").cuposDisponibles(5)
                .fechaInicio(LocalDate.now().minusYears(2)).fechaFin(LocalDate.now().minusYears(1)).estado(EstadoPrograma.CERRADO).build();
        aceptada(programaRepository.save(anterior).getId());
        Programa rechazado = Programa.builder().nombre("Rechazado").tipo(TipoPrograma.TALLER).cuposDisponibles(5)
                .fechaInicio(LocalDate.now()).fechaFin(LocalDate.now()).estado(EstadoPrograma.CERRADO).build();
        postulacionRepository.save(Postulacion.builder().usuario(persona).programa(programaRepository.save(rechazado))
                .fechaPostulacion(LocalDate.now()).estado(EstadoPostulacion.RECHAZADA).build());
        recargar();

        mockMvc.perform(get("/api/seguimiento/usuario/{u}", persona.getId()).header("Authorization", admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].nombrePrograma", contains("Curso seguimiento", "Taller anterior")))
                .andExpect(jsonPath("$[0].resumen.total", is(3))).andExpect(jsonPath("$[1].resumen.porcentaje", nullValue()));
    }

    @Test
    @DisplayName("La persona ve sus programas con el resultado y los módulos, pero sin notas, evidencias ni responsables")
    void misProgramas() throws Exception {
        registrar(modulos.get(0), Map.of("estado", "APROBADO", "nota", 85.5, "evidencia", "Acta reservada")).andExpect(status().isOk());
        recargar();
        mockMvc.perform(get("/api/seguimiento/mis-programas").header("Authorization", beneficiario)).andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1))).andExpect(jsonPath("$[0].nombrePrograma", is("Curso seguimiento")))
                .andExpect(jsonPath("$[0].finalizado", is(false))).andExpect(jsonPath("$[0].resultado", is("PENDIENTE")))
                .andExpect(jsonPath("$[0].avance.porcentaje", is(33)))
                .andExpect(jsonPath("$[0].modulos[*].estado", contains("APROBADO", "SIN_INFORMACION", "SIN_INFORMACION")))
                .andExpect(content().string(not(anyOf(containsString("85.5"), containsString("Acta reservada"), containsString("Administrador")))));
        // Cada quien ve solo los suyos, y sin sesión no se ve nada.
        mockMvc.perform(get("/api/seguimiento/mis-programas").header("Authorization", admin)).andExpect(jsonPath("$[?(@.idPostulacion == " + idPostulacion + ")]", hasSize(0)));
        mockMvc.perform(get("/api/seguimiento/mis-programas")).andExpect(status().is4xxClientError());
    }

    @Test
    @DisplayName("Al eliminar la cuenta se va también su avance")
    void eliminarCuenta() throws Exception {
        registrar(modulos.get(0), Map.of("estado", "EN_CURSO")).andExpect(status().isOk());
        recargar();
        bajaDeCuentaService.eliminarConSusDatos(usuarioRepository.findById(persona.getId()).orElseThrow());
        recargar();
        assertThat(avanceRepository.findByPostulacionId(idPostulacion)).isEmpty();
    }

    @Test
    @DisplayName("Los módulos guardados como simples nombres pasan a registros, en orden y una sola vez")
    void conservaModulosAnteriores() {
        Long id = programaRepository.save(Programa.builder().nombre("Programa antiguo").tipo(TipoPrograma.CURSO).cuposDisponibles(5)
                .fechaInicio(LocalDate.now()).fechaFin(LocalDate.now()).estado(EstadoPrograma.CERRADO).build()).getId();
        entityManager.flush();
        // Una tabla temporal tapa a la real: la prueba no depende de si esta base tuvo la versión anterior.
        jdbc.execute("CREATE TEMP TABLE programa_modulo (id_programa BIGINT, modulo VARCHAR(255), orden INTEGER) ON COMMIT DROP");
        jdbc.update("INSERT INTO programa_modulo VALUES (?, 'Segundo', 1), (?, 'Primero', 0)", id, id);

        modulosAnteriores.run();
        modulosAnteriores.run();

        entityManager.clear();
        assertThat(programaRepository.findById(id).orElseThrow().getModulos()).extracting("nombre").containsExactly("Primero", "Segundo");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM programa_modulo", Integer.class)).isZero();
    }
}
