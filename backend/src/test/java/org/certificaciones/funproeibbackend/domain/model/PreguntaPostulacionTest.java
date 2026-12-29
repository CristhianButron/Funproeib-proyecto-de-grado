package org.certificaciones.funproeibbackend.domain.model;

import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoRespuesta;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Pregunta de postulación - tipos, rangos, opciones y condiciones")
class PreguntaPostulacionTest {

    private static final Programa PROGRAMA = Programa.builder().id(2L).build();

    private static PreguntaPostulacion de(TipoRespuesta tipo, String... opciones) {
        return PreguntaPostulacion.builder().id(1L).programa(PROGRAMA).tipo(tipo).opciones(List.of(opciones)).build();
    }

    @ParameterizedTest(name = "{0}: \"{1}\" se guarda como \"{2}\"")
    @CsvSource({
            "TEXTO,             ' Me interesa ',  Me interesa",
            "NUMERO,            '3,50',           3.5",
            "NUMERO,            -12,              -12",
            "NUMERO,            100,              100",
            "FECHA,             2024-02-29,       2024-02-29",
            "BOOLEANO,          SI,               SI",
            "SELECCION_UNICA,   Salud,            Salud"})
    void normalizar_valido(TipoRespuesta tipo, String valor, String esperado) {
        assertThat(conOpcionesSiHaceFalta(tipo).normalizar(valor)).isEqualTo(esperado);
    }

    @ParameterizedTest(name = "{0}: rechaza \"{1}\"")
    @CsvSource({
            "TEXTO,              '   '",
            "NUMERO,             doce",
            "NUMERO,             1e999999999",
            "NUMERO,             '1.2.3'",
            "FECHA,              2025-02-29",
            "FECHA,              29/02/2024",
            "BOOLEANO,           quizás",
            "SELECCION_UNICA,    Deporte",
            "SELECCION_MULTIPLE, Deporte"})
    void normalizar_invalido(TipoRespuesta tipo, String valor) {
        assertThatThrownBy(() -> conOpcionesSiHaceFalta(tipo).normalizar(valor)).isInstanceOf(BusinessException.class);
    }

    private static PreguntaPostulacion conOpcionesSiHaceFalta(TipoRespuesta tipo) {
        return tipo.esSeleccion() ? de(tipo, "Educación", "Salud") : de(tipo);
    }

    @Test
    @DisplayName("Selección múltiple: guarda sin repetir y en el orden de la pregunta, y rechaza si una sola no existe")
    void normalizar_multiple() {
        PreguntaPostulacion p = de(TipoRespuesta.SELECCION_MULTIPLE, "Quechua", "Aymara", "Guaraní");

        assertThat(p.normalizar("Guaraní\nQuechua\nGuaraní")).isEqualTo("Quechua\nGuaraní");
        assertThatThrownBy(() -> p.normalizar("Quechua\nInglés")).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("El rango incluye sus extremos, en números y en fechas")
    void normalizar_rango() {
        PreguntaPostulacion numero = de(TipoRespuesta.NUMERO);
        numero.setMinimo("0");
        numero.setMaximo("10");
        assertThatCode(() -> { numero.normalizar("0"); numero.normalizar("10"); }).doesNotThrowAnyException();
        assertThatThrownBy(() -> numero.normalizar("-1")).hasMessageContaining("menor que 0");
        assertThatThrownBy(() -> numero.normalizar("10,01")).hasMessageContaining("mayor que 10");

        PreguntaPostulacion fecha = de(TipoRespuesta.FECHA);
        fecha.setMinimo("2026-01-01");
        assertThatCode(() -> fecha.normalizar("2026-01-01")).doesNotThrowAnyException();
        assertThatThrownBy(() -> fecha.normalizar("2025-12-31")).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Rechaza configuraciones sin sentido")
    void validarConfiguracion_invalida() {
        assertThatThrownBy(() -> de(TipoRespuesta.SELECCION_UNICA, "Única").validarConfiguracion()).hasMessageContaining("dos opciones");
        assertThatThrownBy(() -> de(TipoRespuesta.SELECCION_UNICA, "A", "A").validarConfiguracion()).hasMessageContaining("repetidas");
        assertThatThrownBy(() -> de(TipoRespuesta.SELECCION_MULTIPLE, "A\nB", "C").validarConfiguracion()).hasMessageContaining("una sola línea");
        assertThatThrownBy(() -> de(TipoRespuesta.TEXTO, "A", "B").validarConfiguracion()).hasMessageContaining("Solo las preguntas de selección");

        PreguntaPostulacion texto = de(TipoRespuesta.TEXTO);
        texto.setMinimo("1");
        assertThatThrownBy(texto::validarConfiguracion).hasMessageContaining("mínimo y máximo");

        PreguntaPostulacion invertido = de(TipoRespuesta.NUMERO);
        invertido.setMinimo("10");
        invertido.setMaximo("9");
        assertThatThrownBy(invertido::validarConfiguracion).hasMessageContaining("mayor que el máximo");
    }

    @Test
    @DisplayName("La condición debe ser del mismo programa, de respuesta cerrada y con un valor posible")
    void validarConfiguracion_condicion() {
        PreguntaPostulacion p = de(TipoRespuesta.TEXTO);
        p.setValorCondicion("SI");

        p.setCondicion(PreguntaPostulacion.builder().id(9L).programa(Programa.builder().id(3L).build()).tipo(TipoRespuesta.BOOLEANO).build());
        assertThatThrownBy(p::validarConfiguracion).hasMessageContaining("mismo programa");

        p.setCondicion(de(TipoRespuesta.TEXTO));
        assertThatThrownBy(p::validarConfiguracion).hasMessageContaining("sí/no");

        p.setCondicion(de(TipoRespuesta.SELECCION_UNICA, "A", "B"));
        assertThatThrownBy(p::validarConfiguracion).hasMessageContaining("opciones");

        p.setCondicion(de(TipoRespuesta.BOOLEANO));
        assertThatCode(p::validarConfiguracion).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Las condiciones se encadenan: si la primera deja de cumplirse, las siguientes tampoco aplican")
    void aplica_encadenada() {
        PreguntaPostulacion trabajo = de(TipoRespuesta.BOOLEANO);
        PreguntaPostulacion area = PreguntaPostulacion.builder().id(2L).condicion(trabajo).valorCondicion("SI").build();
        PreguntaPostulacion nivel = PreguntaPostulacion.builder().id(3L).condicion(area).valorCondicion("Educación").build();

        assertThat(nivel.aplica(Map.of(1L, "SI", 2L, "Educación"))).isTrue();
        assertThat(nivel.aplica(Map.of(1L, "NO", 2L, "Educación"))).isFalse();
        assertThat(nivel.aplica(Map.of())).isFalse();
        assertThat(trabajo.aplica(Map.of())).isTrue();
    }
}
