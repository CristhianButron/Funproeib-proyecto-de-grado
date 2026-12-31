package org.certificaciones.funproeibbackend.integration;

import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import org.certificaciones.funproeibbackend.domain.model.Programa;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.domain.repository.ProgramaRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.infrastructure.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Prueba de integración real (Controller -> Service -> Repository ->
 * PostgreSQL, base funproeib_test_db) de la regla de negocio agregada en
 * esta sesión: el estado final de aprovechamiento (Pendiente / Abandono /
 * Aprobado / Reprobado) de un beneficiario.
 *
 * Cubre, con peticiones HTTP reales sobre una base real, exactamente lo que
 * antes solo se había verificado a mano con curl + Playwright durante el
 * desarrollo:
 *   - Abandono se puede registrar en cualquier momento (programa en curso).
 *   - Aprobado/Reprobado se rechazan mientras el programa no haya finalizado.
 *   - Una vez finalizado, Aprobado/Reprobado sí se pueden registrar.
 *
 * Con .apply(springSecurity()) el filtro de JWT/roles real queda activo
 * (no se lo salta como el resto de las pruebas de controlador), así que
 * las peticiones administrativas llevan un token real generado por
 * JwtService para el admin que ya siembra DataInitializer.
 */
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: ciclo de vida de una postulación y su aprovechamiento")
class PostulacionAprovechamientoIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired private CiudadRepository ciudadRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ProgramaRepository programaRepository;
    @Autowired private JwtService jwtService;

    private String tokenAdmin;

    @TempDir
    static Path carpetaSubidas;

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("app.uploads.dir", () -> carpetaSubidas.toString());
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
        Usuario admin = usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow();
        tokenAdmin = "Bearer " + jwtService.generarToken(admin.getId(), admin.getRol(), Set.of(), Set.of());
    }

    private Long idCiudadLaPaz() {
        Ciudad laPaz = ciudadRepository.findFirstByNombreIgnoreCaseAndPaisNombreIgnoreCase("La Paz", "Bolivia")
                .orElseThrow();
        return laPaz.getId();
    }

    /** Registra un postulante nuevo (vía API real, pública) y devuelve su id. */
    private Long crearPostulante(String correo, String ci) throws Exception {
        Map<String, Object> request = Map.ofEntries(
                Map.entry("nombre", "Beneficiario"),
                Map.entry("apellidoPaterno", "DePrueba"),
                Map.entry("correo", correo),
                Map.entry("ci", ci),
                Map.entry("genero", "FEMENINO"),
                Map.entry("fechaNacimiento", "1995-05-05"),
                Map.entry("nivelEducativo", "LICENCIATURA"),
                Map.entry("idCiudad", idCiudadLaPaz()),
                Map.entry("idCiudadNacimiento", idCiudadLaPaz()),
                Map.entry("estadoCivil", "SOLTERO"),
                Map.entry("carreras", List.of("Pedagogía"))
        );
        // El registro ahora exige las dos fotos del carnet (multipart/form-data);
        // esta prueba no inicia sesión como el postulante, solo lo crea.
        MockMultipartFile datos = new MockMultipartFile("datos", "datos.json", "application/json",
                objectMapper.writeValueAsBytes(request));
        // Bytes reales de cabecera JPEG: el servicio ahora valida el
        // contenido real del archivo, no solo su extensión.
        byte[] jpegValido = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00, 0x01, 0x02};
        MockMultipartFile carnetAnverso = new MockMultipartFile("carnetAnverso", "anverso.jpg", "image/jpeg", jpegValido);
        MockMultipartFile carnetReverso = new MockMultipartFile("carnetReverso", "reverso.jpg", "image/jpeg", jpegValido);

        String body = mockMvc.perform(multipart("/api/usuarios/registro")
                        .file(datos).file(carnetAnverso).file(carnetReverso))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) objectMapper.readValue(body, Map.class).get("id")).longValue();
    }

    /**
     * Crea un programa con las fechas dadas y lo abre (acciones de admin).
     * Devuelve su id.
     *
     * Si fechaFin ya pasó, no se puede crear/abrir así directamente (ver
     * ProgramaServiceImpl: no deja crear ni abrir un programa ya vencido,
     * justamente el bug que esta regla corrige). Para simular un programa
     * "ya finalizado" en la prueba sin violar esa regla, se crea y abre con
     * una fechaFin todavía válida y recién después se retrasa directamente
     * en la base -como pasaría en la vida real: se abrió bien y el tiempo
     * avanzó hasta vencerlo-.
     */
    private Long crearProgramaAbierto(String nombre, LocalDate fechaInicio, LocalDate fechaFin) throws Exception {
        boolean yaVencido = fechaFin.isBefore(LocalDate.now());
        LocalDate fechaFinParaCrear = yaVencido ? LocalDate.now() : fechaFin;

        Map<String, Object> request = Map.of(
                "nombre", nombre, "tipo", "TALLER", "edicion", "2026",
                "fechaInicio", fechaInicio.toString(), "fechaFin", fechaFinParaCrear.toString(),
                "cuposDisponibles", 5
        );
        String body = mockMvc.perform(post("/api/programas")
                        .header("Authorization", tokenAdmin)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = ((Number) objectMapper.readValue(body, Map.class).get("id")).longValue();

        mockMvc.perform(patch("/api/programas/{id}/estado", id).header("Authorization", tokenAdmin).param("estado", "ABIERTO"))
                .andExpect(status().isOk());

        if (yaVencido) {
            Programa programa = programaRepository.findById(id).orElseThrow();
            programa.setFechaFin(fechaFin);
            programaRepository.save(programa);
        }
        return id;
    }

    private Long crearPostulacionAceptada(Long idUsuario, Long idPrograma) throws Exception {
        String body = mockMvc.perform(post("/api/postulaciones")
                        .header("Authorization", tokenAdmin)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idUsuario", idUsuario, "idPrograma", idPrograma))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long idPostulacion = ((Number) objectMapper.readValue(body, Map.class).get("id")).longValue();

        // Sin evaluación no se puede aceptar.
        mockMvc.perform(patch("/api/postulaciones/{id}/estado", idPostulacion)
                        .header("Authorization", tokenAdmin).param("estado", "ACEPTADA"))
                .andExpect(status().isUnprocessableEntity());

        String criterios = mockMvc.perform(get("/api/criterios/activos").header("Authorization", tokenAdmin))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Map<String, Object>> detalles = ((List<?>) objectMapper.readValue(criterios, List.class)).stream()
                .map(c -> Map.<String, Object>of("idCriterio", ((Map<?, ?>) c).get("id"), "puntaje", 8)).toList();
        mockMvc.perform(post("/api/evaluaciones").header("Authorization", tokenAdmin).contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("idPostulacion", idPostulacion, "detalles", detalles))))
                .andExpect(status().isCreated());

        mockMvc.perform(patch("/api/postulaciones/{id}/estado", idPostulacion)
                        .header("Authorization", tokenAdmin).param("estado", "ACEPTADA"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/postulaciones/{id}/historial", idPostulacion).header("Authorization", tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].estadoNuevo", is(List.of("INCOMPLETA", "PENDIENTE", "EVALUADA", "ACEPTADA"))));
        return idPostulacion;
    }

    @Test
    @DisplayName("Abandono se puede registrar aunque el programa todavía esté en curso")
    void registrarAbandono_programaEnCurso_seRegistraCorrectamente() throws Exception {
        Long idUsuario = crearPostulante("integracion.abandono@gmail.com", "7002001");
        Long idPrograma = crearProgramaAbierto("Taller en curso (integración)",
                LocalDate.now().minusDays(5), LocalDate.now().plusMonths(2));
        Long idPostulacion = crearPostulacionAceptada(idUsuario, idPrograma);

        mockMvc.perform(patch("/api/postulaciones/{id}/aprovechamiento", idPostulacion)
                        .header("Authorization", tokenAdmin).param("estado", "ABANDONO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoAprovechamiento", is("ABANDONO")));
    }

    @Test
    @DisplayName("Aprobado se rechaza mientras el programa no haya finalizado")
    void registrarAprobado_programaEnCurso_esRechazado() throws Exception {
        Long idUsuario = crearPostulante("integracion.aprobadotemprano@gmail.com", "7002002");
        Long idPrograma = crearProgramaAbierto("Taller en curso 2 (integración)",
                LocalDate.now().minusDays(5), LocalDate.now().plusMonths(2));
        Long idPostulacion = crearPostulacionAceptada(idUsuario, idPrograma);

        mockMvc.perform(patch("/api/postulaciones/{id}/aprovechamiento", idPostulacion)
                        .header("Authorization", tokenAdmin).param("estado", "APROBADO"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje", org.hamcrest.Matchers.containsString("finalice")));
    }

    @Test
    @DisplayName("Aprobado se acepta una vez que el programa ya finalizó")
    void registrarAprobado_programaFinalizado_seRegistraCorrectamente() throws Exception {
        Long idUsuario = crearPostulante("integracion.aprobadofinal@gmail.com", "7002003");
        Long idPrograma = crearProgramaAbierto("Taller finalizado (integración)",
                LocalDate.now().minusMonths(3), LocalDate.now().minusDays(1));
        Long idPostulacion = crearPostulacionAceptada(idUsuario, idPrograma);

        mockMvc.perform(patch("/api/postulaciones/{id}/aprovechamiento", idPostulacion)
                        .header("Authorization", tokenAdmin).param("estado", "APROBADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoAprovechamiento", is("APROBADO")));
    }

    @Test
    @DisplayName("El reporte de beneficiarios refleja el aprovechamiento registrado")
    void reporteDeBeneficiarios_incluyeElAprovechamientoRegistrado() throws Exception {
        Long idUsuario = crearPostulante("integracion.reporte@gmail.com", "7002004");
        Long idPrograma = crearProgramaAbierto("Taller para reporte (integración)",
                LocalDate.now().minusMonths(3), LocalDate.now().minusDays(1));
        Long idPostulacion = crearPostulacionAceptada(idUsuario, idPrograma);

        mockMvc.perform(patch("/api/postulaciones/{id}/aprovechamiento", idPostulacion)
                        .header("Authorization", tokenAdmin).param("estado", "REPROBADO"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/reportes/generar").header("Authorization", tokenAdmin).contentType("application/json")
                        .content("{\"filtro\":{\"idPrograma\":" + idPrograma + "},\"columnas\":[\"PROGRAMA\",\"RESULTADO\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total", is(1)))
                .andExpect(jsonPath("$.filas[0][1]", is("Reprobado")));
    }

    @Test
    @DisplayName("El postulante ve la decisión, pero no su puntaje ni los criterios con que se califica")
    void postulante_veDecision_peroNoPuntaje() throws Exception {
        Long dueno = crearPostulante("integracion.resultado@gmail.com", "7002010");
        Long idPrograma = crearProgramaAbierto("Taller resultado (integración)", LocalDate.now().plusDays(5), LocalDate.now().plusMonths(2));
        Long idPostulacion = crearPostulacionAceptada(dueno, idPrograma);
        String tokenDueno = "Bearer " + jwtService.generarToken(dueno, RolUsuario.POSTULANTE, Set.of(), Set.of());

        String postulacion = mockMvc.perform(get("/api/postulaciones/{id}", idPostulacion).header("Authorization", tokenDueno))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado", is("ACEPTADA")))
                .andReturn().getResponse().getContentAsString();
        assertThat(postulacion).doesNotContainIgnoringCase("puntaje").doesNotContainIgnoringCase("criterio");
        for (String ruta : List.of("/api/evaluaciones/postulacion/" + idPostulacion, "/api/criterios", "/api/criterios/activos")) {
            mockMvc.perform(get(ruta).header("Authorization", tokenDueno)).andExpect(status().isForbidden());
        }
    }
}
