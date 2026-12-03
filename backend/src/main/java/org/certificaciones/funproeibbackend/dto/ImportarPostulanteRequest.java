package org.certificaciones.funproeibbackend.dto;

import org.certificaciones.funproeibbackend.model.enums.Genero;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

// Carga puntual de postulantes desde fuentes externas (p. ej. respuestas de un formulario ya cerrado); nunca dispara correo.
@Data
public class ImportarPostulanteRequest {

    @NotNull
    private Long idPrograma;

    @NotBlank
    private String correo;

    @NotBlank
    private String nombre;

    @NotBlank
    private String apellidoPaterno;

    private String apellidoMaterno;

    private String telefono;

    private Genero genero;

    private LocalDate fechaNacimiento;

    private String autoidentificacionEtnica;

    @NotNull
    private LocalDate fechaPostulacion;

    private List<ImportarRespuestaItem> respuestas;
}
