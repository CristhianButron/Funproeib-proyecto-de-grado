package org.certificaciones.funproeibbackend.application.usuarios.usecase;


import org.certificaciones.funproeibbackend.application.usuarios.dto.ListaNegraCandidatoResponse;
import org.certificaciones.funproeibbackend.application.usuarios.dto.ListaNegraRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.ListaNegraResponse;
import java.util.List;

public interface ListaNegraService {
    ListaNegraResponse agregar(ListaNegraRequest request);
    boolean estaEnListaNegra(String ci);
    List<ListaNegraResponse> listarActivos();
    ListaNegraResponse desactivar(Long id);

    // Postulantes con abandono aún no bloqueados: no entran automático, lo decide un ADMIN caso por caso.
    List<ListaNegraCandidatoResponse> listarCandidatosAbandono();
}
