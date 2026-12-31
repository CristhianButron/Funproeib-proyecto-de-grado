package org.certificaciones.funproeibbackend.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.certificaciones.funproeibbackend.application.port.LectorCarnet;
import org.certificaciones.funproeibbackend.application.usuarios.service.ColaLecturasCarnet;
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
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;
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
    @Autowired private ColaLecturasCarnet cola;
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

        when(lector.leer(JPEG, JPEG)).thenReturn(new DatosCarnet(new Campo(usuario.getCi(), 0.99), null, new Campo("CARLA", 0.99), new Campo("ROJAS", 0.99), null, null, null));
        despacho.leerPendientes();

        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin)
                .andExpect(jsonPath("$.estado").value("LISTA"))
                .andExpect(jsonPath("$.ci.resultado").value("COINCIDE"))
                .andExpect(jsonPath("$.nombres.resultado").value("COINCIDE"))
                .andExpect(jsonPath("$.apellidos.resultado").value("NO_COINCIDE"))
                .andExpect(jsonPath("$.apellidos.leido").value("ROJAS"));
        // Un dato no coincide: queda para que la revise una persona.
        assertThat(usuarioRepository.findById(usuario.getId()).orElseThrow().getIdentidadVerificada()).isFalse();
    }

    private static DatosCarnet todoCoincide(Usuario u) {
        return new DatosCarnet(new Campo(u.getCi(), 0.99), null, new Campo("CARLA", 0.99), new Campo("QUISPE", 0.99), null, null, new Campo("2099-01-01", 0.99));
    }

    private Usuario actual(Usuario u) {
        em.flush();
        em.clear();
        return usuarioRepository.findById(u.getId()).orElseThrow();
    }

    @Test
    @DisplayName("Si todo coincide se habilita sola y marcada; al deshacerlo, ya no se habilita sola aunque vuelva a coincidir")
    void verificacionAutomatica() throws Exception {
        Usuario usuario = registrar();
        when(lector.leer(any(), any())).thenReturn(todoCoincide(usuario));
        despacho.leerPendientes();
        assertThat(actual(usuario).getIdentidadVerificada()).isTrue();
        pedir(get("/api/usuarios/pendientes-identidad"), admin).andExpect(jsonPath("$[?(@.id == " + usuario.getId() + ")]").isEmpty());

        String enlace = pedirCorreccion(usuario);
        Usuario enRevision = actual(usuario);
        assertThat(enRevision.getIdentidadVerificada()).isFalse();
        assertThat(enRevision.getVerificadaAutomaticamente()).isFalse();
        // Mientras se espera a la persona no es una tarea del administrador.
        pedir(get("/api/usuarios/pendientes-identidad"), admin).andExpect(jsonPath("$[?(@.id == " + usuario.getId() + ")]").isEmpty());
        entregar(enlace, JPEG).andExpect(status().isNoContent());
        em.flush();
        despacho.leerPendientes();
        assertThat(actual(usuario).getIdentidadVerificada()).isFalse();
        pedir(get("/api/usuarios/pendientes-identidad"), admin).andExpect(jsonPath("$[?(@.id == " + usuario.getId() + ")]").isNotEmpty());

        pedir(patch("/api/usuarios/{id}/identidad/verificar", usuario.getId()), admin).andExpect(status().isOk())
                .andExpect(jsonPath("$.identidadVerificada").value(true)).andExpect(jsonPath("$.verificadaAutomaticamente").value(false));
    }

    @Test
    @DisplayName("Tras corregir unas fotos que revisó una persona sí puede habilitarse sola, y una persona puede confirmarla")
    void automaticaTrasCorregir() throws Exception {
        Usuario usuario = registrar();
        when(lector.leer(any(), any())).thenReturn(DatosCarnet.ILEGIBLE);
        despacho.leerPendientes();
        assertThat(actual(usuario).getIdentidadVerificada()).isFalse();
        entregar(pedirCorreccion(usuario), JPEG).andExpect(status().isNoContent());
        em.flush();
        when(lector.leer(any(), any())).thenReturn(todoCoincide(usuario));
        despacho.leerPendientes();
        assertThat(actual(usuario).getVerificadaAutomaticamente()).isTrue();
        pedir(patch("/api/usuarios/{id}/identidad/verificar", usuario.getId()), admin).andExpect(jsonPath("$.verificadaAutomaticamente").value(false));
        // Confirmada por una persona, ya no se deshace pidiendo una corrección.
        pedir(patch("/api/usuarios/{id}/identidad/correccion", usuario.getId()).contentType("application/json").content("{\"motivo\":\"x\"}"), admin)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Con la verificación automática desactivada todas esperan a una persona")
    void automaticaDesactivada() throws Exception {
        Object real = AopTestUtils.getUltimateTargetObject(cola);
        ReflectionTestUtils.setField(real, "verificacionAutomatica", false);
        try {
            Usuario usuario = registrar();
            when(lector.leer(any(), any())).thenReturn(todoCoincide(usuario));
            despacho.leerPendientes();
            assertThat(actual(usuario).getIdentidadVerificada()).isFalse();
        } finally {
            ReflectionTestUtils.setField(real, "verificacionAutomatica", true);
        }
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

    private String pedirCorreccion(Usuario usuario) throws Exception {
        pedir(patch("/api/usuarios/{id}/identidad/correccion", usuario.getId()).contentType("application/json")
                .content("{\"motivo\":\"  La foto del anverso está borrosa  \",\"segundos\":50,\"conOcr\":true}"), admin)
                .andExpect(status().isOk()).andExpect(jsonPath("$.motivoCorreccion").value("La foto del anverso está borrosa"))
                .andExpect(jsonPath("$.identidadVerificada").value(false));
        em.flush();
        return usuarioRepository.findById(usuario.getId()).orElseThrow().getTokenCorreccion();
    }

    private ResultActions entregar(String token, byte[] anverso) throws Exception {
        return mockMvc.perform(multipart("/api/usuarios/corregir-carnet")
                .file(new MockMultipartFile("carnetAnverso", "nueva.jpg", "image/jpeg", anverso))
                .file(new MockMultipartFile("carnetReverso", "nueva.jpg", "image/jpeg", JPEG)).param("token", token));
    }

    @Test
    @DisplayName("Corrección: la cuenta se conserva, la persona sube fotos nuevas sin sesión y se vuelven a leer")
    void correccion() throws Exception {
        Usuario usuario = registrar();
        when(lector.leer(any(), any())).thenReturn(new DatosCarnet(new Campo("1", 0.99), null, null, null, null, new Campo("2", 0.99), new Campo("2020-01-01", 0.99)));
        despacho.leerPendientes();
        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin).andExpect(jsonPath("$.vencido").value(true))
                .andExpect(jsonPath("$.vencimiento").value("2020-01-01")).andExpect(jsonPath("$.ciReverso").value("2"));
        String fotoAnterior = usuarioRepository.findById(usuario.getId()).orElseThrow().getRutaCarnetAnverso();

        String enlace = pedirCorreccion(usuario);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM correo_saliente WHERE destinatario = ? AND tipo = 'CORRECCION_CARNET'", Long.class, usuario.getCorreo())).isOne();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM correo_saliente WHERE destinatario = ? AND tipo = 'RECHAZO_IDENTIDAD'", Long.class, usuario.getCorreo())).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM tiempo_revision WHERE segundos = 50 AND con_ocr AND decision = 'CORRECCION'", Long.class)).isPositive();
        mockMvc.perform(get("/api/usuarios/corregir-carnet").param("token", enlace)).andExpect(status().isOk())
                .andExpect(jsonPath("$.motivo").value("La foto del anverso está borrosa")).andExpect(jsonPath("$.length()").value(2));

        // Un archivo que no es una foto no gasta el enlace.
        entregar(enlace, new byte[]{1, 2, 3, 4}).andExpect(status().isUnprocessableEntity());
        entregar(enlace, JPEG).andExpect(status().isNoContent());
        em.flush();
        em.clear();

        Usuario corregido = usuarioRepository.findById(usuario.getId()).orElseThrow();
        assertThat(corregido.getMotivoCorreccion()).isNull();
        assertThat(corregido.getIdentidadVerificada()).isFalse();
        assertThat(corregido.getRutaCarnetAnverso()).isNotEqualTo(fotoAnterior);
        pedir(get("/api/usuarios/{id}/carnet/lectura", usuario.getId()), admin).andExpect(jsonPath("$.estado").value("PENDIENTE"));
        // El enlace sirve una sola vez.
        entregar(enlace, JPEG).andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Corrección: enlace vencido, enlace reemplazado, sin motivo, sin permiso y cuenta ya verificada")
    void correccionRechazada() throws Exception {
        Usuario usuario = registrar();
        String anterior = pedirCorreccion(usuario);
        String vigente = pedirCorreccion(usuario);
        entregar(anterior, JPEG).andExpect(status().isUnprocessableEntity());

        jdbc.update("UPDATE usuario SET token_correccion_expira = now() - interval '1 minute' WHERE id_usuario = ?", usuario.getId());
        em.clear();
        entregar(vigente, JPEG).andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.mensaje", org.hamcrest.Matchers.containsString("venció")));

        MockHttpServletRequestBuilder sinMotivo = patch("/api/usuarios/{id}/identidad/correccion", usuario.getId()).contentType("application/json").content("{\"motivo\":\" \"}");
        pedir(sinMotivo, admin).andExpect(status().isUnprocessableEntity());
        pedir(patch("/api/usuarios/{id}/identidad/correccion", usuario.getId()).contentType("application/json").content("{\"motivo\":\"x\"}"),
                token(usuario.getId(), RolUsuario.POSTULANTE)).andExpect(status().isForbidden());

        // Verificar cierra la corrección: el enlace ya no puede cambiar las fotos de una cuenta verificada.
        String ultimo = pedirCorreccion(usuario);
        pedir(patch("/api/usuarios/{id}/identidad/verificar", usuario.getId()), admin).andExpect(status().isOk()).andExpect(jsonPath("$.motivoCorreccion").doesNotExist());
        em.flush();
        entregar(ultimo, JPEG).andExpect(status().isUnprocessableEntity());
        pedir(patch("/api/usuarios/{id}/identidad/correccion", usuario.getId()).contentType("application/json").content("{\"motivo\":\"x\"}"), admin)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Si las fotos cambian mientras se leen, el resultado de las anteriores se descarta")
    void fotosReemplazadasDuranteLaLectura() throws Exception {
        Usuario usuario = registrar();
        when(lector.leer(any(), any())).thenAnswer(inv -> {
            jdbc.update("UPDATE usuario SET ruta_carnet_anverso = 'usuario-0/otra.jpg' WHERE id_usuario = ?", usuario.getId());
            em.detach(usuarioRepository.findById(usuario.getId()).orElseThrow());
            return new DatosCarnet(new Campo("1", 0.99), null, null, null, null, null, null);
        });
        despacho.leerPendientes();
        assertThat(lecturaRepository.findById(usuario.getId()).orElseThrow().getCiLeido()).isNull();
    }
}
