package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.certificaciones.funproeibbackend.application.port.LectorCarnet;
import org.certificaciones.funproeibbackend.application.usuarios.service.BajaDeCuentaService;
import org.certificaciones.funproeibbackend.application.usuarios.service.DespachoLecturasCarnet;
import org.certificaciones.funproeibbackend.domain.model.DatosCarnet;
import org.certificaciones.funproeibbackend.domain.model.DatosCarnet.Campo;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.domain.repository.LecturaCarnetRepository;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("integration")
@Transactional
@DisplayName("Integración: lectura automática del carnet")
class LecturaCarnetIntegrationTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};

    @Autowired private WebApplicationContext contexto;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CiudadRepository ciudadRepository;
    @Autowired private LecturaCarnetRepository lecturaRepository;
    @Autowired private DespachoLecturasCarnet despacho;
    @Autowired private BajaDeCuentaService baja;
    @Autowired private JwtService jwtService;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager em;
    @MockitoBean private LectorCarnet lector;
    private MockMvc mockMvc;
    private String admin;

    @TempDir
    static Path carpetaSubidas;

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add("app.uploads.dir", () -> carpetaSubidas.toString());
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        admin = token(usuarioRepository.findByCorreo("admin@funproeib.org").orElseThrow().getId(), RolUsuario.ADMIN);
        when(lector.habilitado()).thenReturn(true);
    }

    private String token(Long id, RolUsuario rol) {
        return "Bearer " + jwtService.generarToken(id, rol, Set.of(), Set.of());
    }

    private Usuario registrar() throws Exception {
        long sufijo = System.nanoTime() % 100000000L;
        Long ciudad = ciudadRepository.findFirstByNombreIgnoreCaseAndPaisNombreIgnoreCase("La Paz", "Bolivia").orElseThrow().getId();
        String correo = "lectura" + sufijo + "@gmail.com";
        byte[] datos = new ObjectMapper().writeValueAsBytes(Map.ofEntries(Map.entry("nombre", "Carla"), Map.entry("apellidoPaterno", "Quispe"),
                Map.entry("correo", correo), Map.entry("ci", "6" + sufijo), Map.entry("genero", "FEMENINO"), Map.entry("fechaNacimiento", "1995-05-05"),
                Map.entry("nivelEducativo", "LICENCIATURA"), Map.entry("idCiudad", ciudad), Map.entry("idCiudadNacimiento", ciudad),
                Map.entry("estadoCivil", "SOLTERO"), Map.entry("carreras", List.of("Pedagogía"))));
        mockMvc.perform(multipart("/api/usuarios/registro")
                        .file(new MockMultipartFile("datos", "datos.json", "application/json", datos))
                        .file(new MockMultipartFile("carnetAnverso", "a.jpg", "image/jpeg", JPEG))
                        .file(new MockMultipartFile("carnetReverso", "r.jpg", "image/jpeg", JPEG)))
                .andExpect(status().isCreated());
        return usuarioRepository.findByCorreo(correo).orElseThrow();
    }

    private ResultActions pedir(MockHttpServletRequestBuilder peticion, String token) throws Exception {
        return mockMvc.perform(peticion.header("Authorization", token));
    }

    @Test
    @DisplayName("El registro deja la lectura pendiente y al terminar se ve la comparación")
    void recorrido() throws Exception {
        Usuario usuario = registrar();
        verify(lector, never()).leer(any(), any());
        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("PENDIENTE")).andExpect(jsonPath("$.ci").doesNotExist());

        when(lector.leer(JPEG, JPEG)).thenReturn(new DatosCarnet(new Campo(usuario.getCi(), 0.99), null, new Campo("CARLA", 0.99), new Campo("ROJAS", 0.99), null));
        despacho.leerPendientes();

        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin)
                .andExpect(jsonPath("$.estado").value("LISTA"))
                .andExpect(jsonPath("$.ci.resultado").value("COINCIDE"))
                .andExpect(jsonPath("$.nombres.resultado").value("COINCIDE"))
                .andExpect(jsonPath("$.apellidos.resultado").value("NO_COINCIDE"))
                .andExpect(jsonPath("$.apellidos.leido").value("ROJAS"));
        // La lectura no decide: la identidad sigue sin verificar.
        assertThat(usuarioRepository.findById(usuario.getId()).orElseThrow().getIdentidadVerificada()).isFalse();
    }

    @Test
    @DisplayName("Si la lectura falla, la cuenta queda registrada y se puede verificar a mano")
    void falla() throws Exception {
        Usuario usuario = registrar();
        when(lector.leer(any(), any())).thenThrow(new IllegalStateException("servicio caído"));
        for (int i = 0; i < 5; i++) {
            jdbc.update("UPDATE lectura_carnet SET proximo_intento = now() - interval '1 day' WHERE id_usuario = ?", usuario.getId());
            em.clear();
            despacho.leerPendientes();
            em.flush();
        }
        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin).andExpect(jsonPath("$.estado").value("FALLIDA"));

        pedir(patch("/api/usuarios/{id}/identidad/verificar", usuario.getId()).param("segundos", "35").param("conOcr", "false"), admin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.identidadVerificada").value(true));
        em.flush();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tiempo_revision WHERE segundos = 35 AND NOT con_ocr AND decision = 'VERIFICADA'", Long.class)).isPositive();

        pedir(post("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin)
                .andExpect(status().isAccepted()).andExpect(jsonPath("$.estado").value("PENDIENTE"));
    }

    @Test
    @DisplayName("Desactivada: el registro funciona y no queda nada pendiente")
    void desactivada() throws Exception {
        when(lector.habilitado()).thenReturn(false);
        Usuario usuario = registrar();
        assertThat(lecturaRepository.existsById(usuario.getId())).isFalse();
        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin)
                .andExpect(jsonPath("$.habilitado").value(false)).andExpect(jsonPath("$.estado").doesNotExist());
        pedir(post("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin).andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Solo un administrador la ve o la pide, y se borra junto con la cuenta")
    void permisosYBaja() throws Exception {
        Usuario usuario = registrar();
        String dueno = token(usuario.getId(), RolUsuario.POSTULANTE);
        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), dueno).andExpect(status().isForbidden());
        pedir(post("/api/usuarios/{id}/carnet/lectura", usuario.getId()), dueno).andExpect(status().isForbidden());

        baja.eliminarConSusDatos(usuario);
        em.flush();
        assertThat(lecturaRepository.existsById(usuario.getId())).isFalse();
    }
}
