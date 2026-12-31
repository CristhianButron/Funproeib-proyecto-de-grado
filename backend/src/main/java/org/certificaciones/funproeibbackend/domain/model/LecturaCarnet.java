package org.certificaciones.funproeibbackend.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoLectura;
import org.certificaciones.funproeibbackend.domain.model.enums.ResultadoCampo;

import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Lectura automática del carnet de una cuenta. Solo ayuda a revisar: no demuestra que el carnet sea auténtico ni decide nada.
@Entity
@Table(name = "lectura_carnet", indexes = @Index(name = "idx_lectura_pendiente", columnList = "estado, proximo_intento"))
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LecturaCarnet {

    private static final List<Duration> ESPERAS = List.of(Duration.ofMinutes(2), Duration.ofMinutes(10), Duration.ofHours(1), Duration.ofHours(6));
    // Por debajo de esto el texto suele venir con letras cambiadas: es mejor decir "no legible" que mostrar un dato dudoso.
    private static final double CONFIANZA_MINIMA = 0.8;
    private static final int LARGO_MAXIMO = 250;
    // Dígito y letra. La extensión declarada también puede ser un departamento (LP, CB), que no es un complemento.
    private static final Pattern COMPLEMENTO = Pattern.compile("\\b\\d[A-Z]\\b");

    // Una lectura por cuenta: volver a leer reemplaza la anterior.
    @Id
    @Column(name = "id_usuario")
    private Long idUsuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20, columnDefinition = "varchar(20) not null")
    private EstadoLectura estado;

    @Column(name = "intentos", nullable = false)
    private int intentos;

    @Column(name = "proximo_intento")
    private LocalDateTime proximoIntento;

    @Column(name = "fecha_lectura")
    private LocalDateTime fechaLectura;

    @Column(name = "ci_leido", length = LARGO_MAXIMO)
    private String ciLeido;

    // El "1B" de 4822012-1B.
    @Column(name = "complemento_leido", length = 10)
    private String complementoLeido;

    @Column(name = "nombres_leidos", length = LARGO_MAXIMO)
    private String nombresLeidos;

    @Column(name = "apellidos_leidos", length = LARGO_MAXIMO)
    private String apellidosLeidos;

    @Column(name = "nombre_completo_leido", length = LARGO_MAXIMO)
    private String nombreCompletoLeido;

    // El número impreso en la otra cara: si es distinto, las fotos pueden ser de dos carnets.
    @Column(name = "ci_reverso_leido", length = LARGO_MAXIMO)
    private String ciReversoLeido;

    @Column(name = "vencimiento_leido")
    private LocalDate vencimientoLeido;

    public static LecturaCarnet pendiente(Long idUsuario, LocalDateTime ahora) {
        return builder().idUsuario(idUsuario).estado(EstadoLectura.PENDIENTE).proximoIntento(ahora).build();
    }

    public void registrar(DatosCarnet datos, LocalDateTime ahora) {
        estado = EstadoLectura.LISTA;
        proximoIntento = null;
        fechaLectura = ahora;
        ciLeido = confiable(datos.ci());
        complementoLeido = confiable(datos.complemento());
        nombresLeidos = confiable(datos.nombres());
        apellidosLeidos = confiable(datos.apellidos());
        nombreCompletoLeido = confiable(datos.nombreCompleto());
        ciReversoLeido = confiable(datos.ciReverso());
        vencimientoLeido = fecha(confiable(datos.vencimiento()));
    }

    /** Se calcula al consultar: un carnet vigente al registrarse puede vencer antes de la revisión. */
    public boolean estaVencido(LocalDate hoy) {
        return vencimientoLeido != null && vencimientoLeido.isBefore(hoy);
    }

    /** Falso también cuando falta leer un número: sin los dos no hay nada que comparar. */
    public boolean carasDistintas() {
        return ciLeido != null && ciReversoLeido != null && !ciLeido.equals(ciReversoLeido);
    }

    public void registrarFallo(LocalDateTime ahora) {
        if (intentos > ESPERAS.size()) {
            estado = EstadoLectura.FALLIDA;
            proximoIntento = null;
        } else {
            proximoIntento = ahora.plus(ESPERAS.get(Math.max(intentos, 1) - 1));
        }
    }

    // Se compara al consultar y no al leer: si un administrador corrige los datos, el resultado queda al día.
    public ResultadoCampo compararCi(Usuario usuario) {
        ResultadoCampo numero = comparar(ciLeido, usuario.getCi());
        if (numero != ResultadoCampo.COINCIDE) {
            return numero;
        }
        Matcher m = COMPLEMENTO.matcher(normalizar(usuario.getCiExtension()));
        String declarado = m.find() ? m.group() : null;
        if (Objects.equals(declarado, complementoLeido)) {
            return ResultadoCampo.COINCIDE;
        }
        // Si falta en un lado puede ser una mala lectura o un olvido al registrarse: lo decide quien revisa.
        return declarado == null || complementoLeido == null ? ResultadoCampo.REVISAR_COMPLEMENTO : ResultadoCampo.NO_COINCIDE;
    }

    /**
     * Si alcanza para habilitar la cuenta sin que la mire una persona: los tres datos coinciden, el carnet está vigente y las
     * dos caras no son de carnets distintos. Ante cualquier duda, incluida una fecha que no se pudo leer, es falso.
     */
    public boolean permiteVerificar(Usuario usuario, LocalDate hoy) {
        return estado == EstadoLectura.LISTA
                && compararCi(usuario) == ResultadoCampo.COINCIDE
                && compararNombres(usuario) == ResultadoCampo.COINCIDE
                && compararApellidos(usuario) == ResultadoCampo.COINCIDE
                && vencimientoLeido != null && !estaVencido(hoy)
                && !carasDistintas();
    }

    public String ciLeidoConComplemento() {
        return ciLeido == null || complementoLeido == null ? ciLeido : ciLeido + "-" + complementoLeido;
    }

    public ResultadoCampo compararNombres(Usuario usuario) {
        if (nombresLeidos != null || nombreCompletoLeido == null) {
            return comparar(nombresLeidos, usuario.getNombre());
        }
        String nombres = sinEspacios(usuario.getNombre());
        String antes = antesDeLosApellidos(usuario);
        // Quitar los apellidos deja exactamente los nombres; si no terminan igual, basta con que empiece por ellos.
        return resultado(todoCoincide(usuario) || (antes != null ? antes.equals(nombres) : empiezaPor(nombres)));
    }

    public ResultadoCampo compararApellidos(Usuario usuario) {
        if (apellidosLeidos != null || nombreCompletoLeido == null) {
            return comparar(apellidosLeidos, apellidos(usuario));
        }
        return resultado(todoCoincide(usuario) || antesDeLosApellidos(usuario) != null);
    }

    // Vale aunque la lectura haya pegado el último nombre con el primer apellido.
    private boolean todoCoincide(Usuario usuario) {
        return sinEspacios(nombreCompletoLeido).equals(sinEspacios(usuario.getNombre()) + sinEspacios(apellidos(usuario)));
    }

    // Solo se corta entre palabras leídas: si no, "MANI" coincidiría con el final de "MAMANI".
    private String antesDeLosApellidos(Usuario usuario) {
        String completo = normalizar(nombreCompletoLeido);
        String apellidos = sinEspacios(apellidos(usuario));
        for (int i = completo.indexOf(' '); i >= 0; i = completo.indexOf(' ', i + 1)) {
            if (sinEspacios(completo.substring(i)).equals(apellidos)) {
                return sinEspacios(completo.substring(0, i));
            }
        }
        return null;
    }

    private boolean empiezaPor(String nombres) {
        String completo = normalizar(nombreCompletoLeido);
        for (int i = completo.indexOf(' '); i >= 0; i = completo.indexOf(' ', i + 1)) {
            if (sinEspacios(completo.substring(0, i)).equals(nombres)) {
                return true;
            }
        }
        return false;
    }

    public static String apellidos(Usuario usuario) {
        String materno = usuario.getApellidoMaterno();
        return materno == null || materno.isBlank() ? usuario.getApellidoPaterno() : usuario.getApellidoPaterno() + " " + materno;
    }

    // Igualdad exacta salvo tildes, ñ, signos y espacios, que la lectura suele perder. Una letra distinta sí se avisa: puede ser otra persona.
    private static ResultadoCampo comparar(String leido, String declarado) {
        return leido == null ? ResultadoCampo.NO_LEGIBLE : resultado(sinEspacios(leido).equals(sinEspacios(declarado)));
    }

    private static ResultadoCampo resultado(boolean coincide) {
        return coincide ? ResultadoCampo.COINCIDE : ResultadoCampo.NO_COINCIDE;
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto == null ? "" : texto.toUpperCase(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^A-Z0-9]+", " ").strip();
    }

    private static String sinEspacios(String texto) {
        return normalizar(texto).replace(" ", "");
    }

    private static LocalDate fecha(String texto) {
        try {
            return texto == null ? null : LocalDate.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String confiable(DatosCarnet.Campo campo) {
        if (campo == null || campo.valor() == null || campo.valor().isBlank() || campo.confianza() < CONFIANZA_MINIMA) {
            return null;
        }
        return campo.valor().length() <= LARGO_MAXIMO ? campo.valor() : campo.valor().substring(0, LARGO_MAXIMO);
    }
}
