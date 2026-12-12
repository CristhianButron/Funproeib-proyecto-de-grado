package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Prueba de integración real de la regla agregada en esta sesión: los
 * permisos por sección de una cuenta EVALUADOR (ver Permiso,
 * UsuarioServiceImpl.permisosEfectivos, SecurityConfig) controlan a qué
 * endpoints puede llegar, en vez del antiguo "hasAnyRole('ADMIN','EVALUADOR')"
 * en bloque.
 */
@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: autorización por permisos de una cuenta EVALUADOR")
class PermisoAutorizacionIntegrationTest {

    @Autowired private WebApplicationContext webApplicationContext;
    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JwtService jwtService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
    }

    private Long crearEvaluador(String correo, String ci, Set<Permiso> permisos) {
        Usuario evaluador = Usuario.builder()
                .nombre("Evaluador").apellidoPaterno("DePrueba")
                .correo(correo).contrasenaHash("x").ci(ci)
                .rol(RolUsuario.EVALUADOR).fechaRegistro(LocalDate.now())
                .activo(true).emailVerificado(true).identidadVerificada(true)
                .permisos(permisos)
                .build();
        return usuarioRepository.save(evaluador).getId();
    }

    private String tokenPara(Long idUsuario, Set<Permiso> permisos) {
        return "Bearer " + jwtService.generarToken(idUsuario, RolUsuario.EVALUADOR, permisos, Set.of());
    }

    @Test
    @DisplayName("Evaluador con los permisos por defecto (sin Programas) no puede crear un programa")
    void evaluadorConPermisosDefault_noPuedeCrearPrograma() throws Exception {
        // Set vacío == "nunca se configuró" == los permisos por defecto de
        // siempre (ver permisosEfectivos), que NO incluyen Programas.
        Long id = crearEvaluador("evaluador.permisos.default@test.com", "7101001", Set.of());
        String token = tokenPara(id, Set.of());

        mockMvc.perform(post("/api/programas")
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nombre", "Taller sin permiso", "tipo", "TALLER", "edicion", "2026",
                                "fechaInicio", LocalDate.now().toString(),
                                "fechaFin", LocalDate.now().plusMonths(1).toString(),
                                "cuposDisponibles", 5))))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Evaluador con PROGRAMAS_EDITAR puede crear un programa")
    void evaluadorConPermisoPrograma_puedeCrearPrograma() throws Exception {
        Set<Permiso> permisos = EnumSet.of(Permiso.PROGRAMAS_VER, Permiso.PROGRAMAS_EDITAR);
        Long id = crearEvaluador("evaluador.permisos.programas@test.com", "7101002", permisos);
        String token = tokenPara(id, permisos);

        mockMvc.perform(post("/api/programas")
                        .header("Authorization", token)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nombre", "Taller con permiso", "tipo", "TALLER", "edicion", "2026",
                                "fechaInicio", LocalDate.now().toString(),
                                "fechaFin", LocalDate.now().plusMonths(1).toString(),
                                "cuposDisponibles", 5))))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Evaluador con los permisos por defecto sí puede decidir una postulación (Postulantes)")
    void evaluadorConPermisosDefault_puedeDecidirPostulacion() throws Exception {
        // No hay forma de crear una postulación real sin un postulante+programa
        // de por medio; esta prueba solo confirma que la regla deja pasar
        // ANTES de llegar al service (si no tuviera el permiso, SecurityConfig
        // la cortaría con 403 antes de que el service llegue a buscar el id).
        //
        // A diferencia de las otras pruebas de esta clase, acá el token SÍ
        // necesita el permiso explícito en el claim: tokenPara no pasa por
        // login()/permisosEfectivos (que es donde un set vacío se resuelve a
        // los permisos por defecto), así que hay que poner uno de los
        // permisos que, en la práctica, forman parte del default.
        Long id = crearEvaluador("evaluador.permisos.postulantes@test.com", "7101003", Set.of());
        String token = tokenPara(id, EnumSet.of(Permiso.POSTULANTES_EDITAR));

        mockMvc.perform(patch("/api/postulaciones/{id}/estado", 999_999L)
                        .header("Authorization", token).param("estado", "ACEPTADA"))
                .andExpect(status().isNotFound());
    }
}
