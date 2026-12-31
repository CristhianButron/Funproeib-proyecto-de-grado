package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.model.DatosCarnet.Campo;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoLectura;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.certificaciones.funproeibbackend.domain.model.enums.ResultadoCampo.*;
import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LecturaCarnet - comparación con los datos declarados")
class LecturaCarnetTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 5, 4, 10, 0);

    private final Usuario usuario = Usuario.builder().ci("1234567").nombre("JOSÉ LUIS").apellidoPaterno("ÑAUPA").apellidoMaterno("QUISPE").build();

    private static LecturaCarnet leida(DatosCarnet datos) {
        LecturaCarnet lectura = LecturaCarnet.pendiente(1L, AHORA);
        lectura.registrar(datos, AHORA);
        return lectura;
    }

    private static Campo campo(String valor) {
        return new Campo(valor, 0.95);
    }

    @Test
    @DisplayName("Solo permite verificar sin una persona si coincide todo, está vigente y las caras no son de carnets distintos")
    void permiteVerificar() {
        LocalDate hoy = AHORA.toLocalDate();
        Campo ci = campo("1234567"), nombres = campo("JOSE LUIS"), apellidos = campo("NAUPA QUISPE"), vigente = campo("2030-01-01");
        assertThat(leida(new DatosCarnet(ci, null, nombres, apellidos, null, null, vigente)).permiteVerificar(usuario, hoy)).isTrue();
        assertThat(leida(new DatosCarnet(ci, null, null, null, campo("JOSE LUIS NAUPA QUISPE"), ci, vigente)).permiteVerificar(usuario, hoy)).isTrue();

        for (DatosCarnet dudoso : java.util.List.of(
                new DatosCarnet(campo("1234568"), null, nombres, apellidos, null, null, vigente),
                new DatosCarnet(ci, campo("1B"), nombres, apellidos, null, null, vigente),
                new DatosCarnet(ci, null, campo("JOSE LUISA"), apellidos, null, null, vigente),
                new DatosCarnet(ci, null, nombres, new Campo("NAUPA QUISPE", 0.5), null, null, vigente),
                new DatosCarnet(ci, null, nombres, apellidos, null, campo("7654321"), vigente),
                new DatosCarnet(ci, null, nombres, apellidos, null, null, campo("2026-05-03")),
                new DatosCarnet(ci, null, nombres, apellidos, null, null, null), DatosCarnet.ILEGIBLE)) {
            assertThat(leida(dudoso).permiteVerificar(usuario, hoy)).as(dudoso.toString()).isFalse();
        }
        assertThat(LecturaCarnet.pendiente(1L, AHORA).permiteVerificar(usuario, hoy)).isFalse();
    }

    @Test
    @DisplayName("Sin tildes ni eñes sigue coincidiendo")
    void coincide() {
        LecturaCarnet l = leida(new DatosCarnet(campo("1234567"), null, campo("JOSE LUIS"), campo("NAUPA QUISPE"), null, null, null));
        assertThat(l.compararCi(usuario)).isEqualTo(COINCIDE);
        assertThat(l.compararNombres(usuario)).isEqualTo(COINCIDE);
        assertThat(l.compararApellidos(usuario)).isEqualTo(COINCIDE);
    }

    @Test
    @DisplayName("Un dígito o una letra distinta se avisa")
    void noCoincide() {
        LecturaCarnet l = leida(new DatosCarnet(campo("1234568"), null, campo("JOSÉ"), campo("ÑAUPA QUISPES"), null, null, null));
        assertThat(l.compararCi(usuario)).isEqualTo(NO_COINCIDE);
        assertThat(l.compararNombres(usuario)).isEqualTo(NO_COINCIDE);
        assertThat(l.compararApellidos(usuario)).isEqualTo(NO_COINCIDE);
    }

    @Test
    @DisplayName("Lo que falta o se leyó con poca confianza es no legible, nunca una discrepancia")
    void noLegible() {
        LecturaCarnet l = leida(new DatosCarnet(new Campo("9999999", 0.5), null, null, null, null, null, null));
        assertThat(l.getCiLeido()).isNull();
        assertThat(l.compararCi(usuario)).isEqualTo(NO_LEGIBLE);
        assertThat(l.compararNombres(usuario)).isEqualTo(NO_LEGIBLE);
        assertThat(l.compararApellidos(usuario)).isEqualTo(NO_LEGIBLE);
    }

    @ParameterizedTest(name = "{0}: nombres {1}, apellidos {2}")
    @DisplayName("Carnet antiguo, con nombres y apellidos en una sola línea")
    @CsvSource({
            "JOSE LUIS ÑAUPA QUISPE, COINCIDE, COINCIDE",
            "JOSE LUIS MARIO ÑAUPA QUISPE, NO_COINCIDE, COINCIDE",
            "JOSE LUIS ROJAS QUISPE, COINCIDE, NO_COINCIDE",
            "PEDRO ROJAS, NO_COINCIDE, NO_COINCIDE",
            "JOSELUIS ÑAUPA QUISPE, COINCIDE, COINCIDE",
            "JOSE LUISÑAUPA QUISPE, COINCIDE, COINCIDE",
            "JOSE LUIS ÑAUPAQUISPE, COINCIDE, COINCIDE",
            "JOSELUIS ROJAS QUISPE, COINCIDE, NO_COINCIDE",
    })
    void nombreCompleto(String leido, String nombres, String apellidos) {
        LecturaCarnet l = leida(new DatosCarnet(null, null, null, null, campo(leido), null, null));
        assertThat(l.compararNombres(usuario)).hasToString(nombres);
        assertThat(l.compararApellidos(usuario)).hasToString(apellidos);
    }

    @Test
    @DisplayName("Un espacio perdido no es una discrepancia")
    void palabrasJuntas() {
        LecturaCarnet l = leida(new DatosCarnet(null, null, campo("JOSELUIS"), campo("ÑAUPAQUISPE"), null, null, null));
        assertThat(l.compararNombres(usuario)).isEqualTo(COINCIDE);
        assertThat(l.compararApellidos(usuario)).isEqualTo(COINCIDE);
    }

    @Test
    @DisplayName("Un apellido que es el final de otro no coincide")
    void apellidoContenidoEnOtro() {
        Usuario mani = Usuario.builder().ci("1").nombre("ANA").apellidoPaterno("MANI").build();
        assertThat(leida(new DatosCarnet(null, null, null, null, campo("ANA MAMANI"), null, null)).compararApellidos(mani)).isEqualTo(NO_COINCIDE);
    }

    @ParameterizedTest(name = "registro {0}, carnet {1}: {2}")
    @DisplayName("El complemento del CI también se compara")
    @CsvSource({
            "1B, 1B, COINCIDE",
            "1b, 1B, COINCIDE",
            "1C, 1B, NO_COINCIDE",
            "1B, , REVISAR_COMPLEMENTO",
            ", 1B, REVISAR_COMPLEMENTO",
            "LP, 1B, REVISAR_COMPLEMENTO",
            "LP, , COINCIDE",
            ", , COINCIDE",
    })
    void complemento(String extension, String leido, String esperado) {
        Usuario u = Usuario.builder().ci("4822012").ciExtension(extension).nombre("ANA").apellidoPaterno("ROJAS").build();
        LecturaCarnet l = leida(new DatosCarnet(campo("4822012"), leido == null ? null : campo(leido), null, null, null, null, null));
        assertThat(l.compararCi(u)).hasToString(esperado);
    }

    @ParameterizedTest(name = "vence {0}, hoy 2026-05-04: vencido = {1}")
    @DisplayName("Avisa si el carnet está vencido; el día del vencimiento todavía vale")
    @CsvSource({"2026-05-03, true", "2026-05-04, false", "2033-05-02, false", "no es fecha, false", ", false"})
    void vencido(String leido, boolean esperado) {
        LecturaCarnet l = leida(new DatosCarnet(null, null, null, null, null, null, leido == null ? null : campo(leido)));
        assertThat(l.estaVencido(LocalDate.of(2026, 5, 4))).isEqualTo(esperado);
    }

    @Test
    @DisplayName("Avisa si el número de las dos caras es distinto, pero no si falta uno o se leyó con poca confianza")
    void carasDistintas() {
        assertThat(leida(new DatosCarnet(campo("1234567"), null, null, null, null, campo("7654321"), null)).carasDistintas()).isTrue();
        assertThat(leida(new DatosCarnet(campo("1234567"), null, null, null, null, campo("1234567"), null)).carasDistintas()).isFalse();
        assertThat(leida(new DatosCarnet(campo("1234567"), null, null, null, null, null, null)).carasDistintas()).isFalse();
        assertThat(leida(new DatosCarnet(campo("1234567"), null, null, null, null, new Campo("7654321", 0.5), null)).carasDistintas()).isFalse();
    }

    @Test
    @DisplayName("Reintenta con esperas crecientes y al final se da por fallida")
    void reintentos() {
        LecturaCarnet l = LecturaCarnet.builder().idUsuario(1L).estado(EstadoLectura.PENDIENTE).intentos(1).build();
        l.registrarFallo(AHORA);
        assertThat(l.getProximoIntento()).isEqualTo(AHORA.plusMinutes(2));

        LecturaCarnet agotada = LecturaCarnet.builder().idUsuario(1L).estado(EstadoLectura.PENDIENTE).intentos(5).build();
        agotada.registrarFallo(AHORA);
        assertThat(agotada.getEstado()).isEqualTo(EstadoLectura.FALLIDA);
        assertThat(agotada.getProximoIntento()).isNull();
    }
}
