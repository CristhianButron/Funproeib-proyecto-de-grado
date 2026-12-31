package org.certificaciones.funproeibbackend.application.usuarios.dto;

import org.certificaciones.funproeibbackend.domain.model.LecturaCarnet;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoLectura;
import org.certificaciones.funproeibbackend.domain.model.enums.ResultadoCampo;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** estado null = nunca se pidió leer este carnet. Los campos solo vienen con la lectura LISTA; ciReverso, solo si no es el del anverso. */
public record LecturaCarnetResponse(boolean habilitado, EstadoLectura estado, LocalDateTime fechaLectura,
                                    Campo ci, Campo nombres, Campo apellidos,
                                    LocalDate vencimiento, boolean vencido, String ciReverso) {

    public record Campo(String declarado, String leido, ResultadoCampo resultado) {
    }

    public static LecturaCarnetResponse de(boolean habilitado, LecturaCarnet lectura, Usuario usuario) {
        if (lectura == null || lectura.getEstado() != EstadoLectura.LISTA) {
            return new LecturaCarnetResponse(habilitado, lectura == null ? null : lectura.getEstado(),
                    null, null, null, null, null, false, null);
        }
        String completo = lectura.getNombreCompletoLeido();
        return new LecturaCarnetResponse(habilitado, lectura.getEstado(), lectura.getFechaLectura(),
                new Campo(ciDeclarado(usuario), lectura.ciLeidoConComplemento(), lectura.compararCi(usuario)),
                new Campo(usuario.getNombre(), lectura.getNombresLeidos() != null ? lectura.getNombresLeidos() : completo,
                        lectura.compararNombres(usuario)),
                new Campo(LecturaCarnet.apellidos(usuario), lectura.getApellidosLeidos() != null ? lectura.getApellidosLeidos() : completo,
                        lectura.compararApellidos(usuario)),
                lectura.getVencimientoLeido(), lectura.estaVencido(LocalDate.now()), lectura.carasDistintas() ? lectura.getCiReversoLeido() : null);
    }

    private static String ciDeclarado(Usuario usuario) {
        String extension = usuario.getCiExtension();
        return extension == null || extension.isBlank() ? usuario.getCi() : usuario.getCi() + " " + extension;
    }
}
