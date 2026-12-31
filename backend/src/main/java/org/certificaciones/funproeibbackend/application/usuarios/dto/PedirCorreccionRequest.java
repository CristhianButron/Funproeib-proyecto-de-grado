package org.certificaciones.funproeibbackend.application.usuarios.dto;

// El motivo lo valida Usuario.pedirCorreccion(). segundos y conOcr: ver MedicionRevision.
public record PedirCorreccionRequest(String motivo, Integer segundos, Boolean conOcr) {
}
