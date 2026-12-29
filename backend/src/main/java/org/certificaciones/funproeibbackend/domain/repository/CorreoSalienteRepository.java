package org.certificaciones.funproeibbackend.domain.repository;

import org.certificaciones.funproeibbackend.domain.model.CorreoSaliente;
import org.certificaciones.funproeibbackend.domain.model.Pagina;
import org.certificaciones.funproeibbackend.domain.model.enums.EstadoCorreo;

import java.time.LocalDateTime;
import java.util.List;

public interface CorreoSalienteRepository extends RepositorioBase<CorreoSaliente, Long> {

    boolean existsByClave(String clave);

    /** Pasa de PENDIENTE a ENVIANDO en una sola sentencia: de dos procesos a la vez, solo uno recibe 1. */
    int reclamar(Long id, LocalDateTime ahora);

    void reemplazarPendientes(String destinatario, String grupo);

    /** Ids de los pendientes a los que ya les toca, del más antiguo al más nuevo. */
    List<Long> buscarPorEnviar(LocalDateTime ahora, int maximo);

    List<CorreoSaliente> findByEstadoAndUltimoIntentoBefore(EstadoCorreo estado, LocalDateTime limite);

    /** Borra el contenido de los fallidos que ya vencieron. */
    void limpiarVencidos(LocalDateTime ahora);

    void deleteByDestinatario(String destinatario);

    /** Del más nuevo al más antiguo; estado null = todos. */
    Pagina<CorreoSaliente> buscarPaginado(EstadoCorreo estado, int pagina, int tamano);

    /** Filas [estado, cantidad]. */
    List<Object[]> contarPorEstado();
}
