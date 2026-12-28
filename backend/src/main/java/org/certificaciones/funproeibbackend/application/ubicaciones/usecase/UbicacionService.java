package org.certificaciones.funproeibbackend.application.ubicaciones.usecase;


import org.certificaciones.funproeibbackend.application.ubicaciones.dto.CiudadResponse;
import org.certificaciones.funproeibbackend.application.ubicaciones.dto.PaisResponse;
import java.util.List;

public interface UbicacionService {
    List<PaisResponse> listarPaises();
    List<CiudadResponse> listarCiudadesPorPais(Long idPais);
}
