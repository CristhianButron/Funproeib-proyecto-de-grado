package org.certificaciones.funproeibbackend.application.programas.dto;

import java.util.List;
import org.certificaciones.funproeibbackend.domain.model.enums.TipoRespuesta;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class PreguntaRequest {

    @NotNull
    private Long idPrograma;

    @NotBlank
    @Size(max = 500)
    private String enunciado;

    private Integer orden = 1;

    // Sin tipo, la pregunta es de texto obligatorio, como antes de existir los tipos.
    @NotNull
    private TipoRespuesta tipo = TipoRespuesta.TEXTO;

    @NotNull
    private Boolean obligatoria = true;

    @Size(max = 50)
    private List<@NotBlank @Size(max = 255) String> opciones;

    @Size(max = 30)
    private String minimo;

    @Size(max = 30)
    private String maximo;

    // Opcional: la pregunta solo aplica si aquella se respondió con valorCondicion.
    private Long idPreguntaCondicion;

    @Size(max = 255)
    private String valorCondicion;
}
