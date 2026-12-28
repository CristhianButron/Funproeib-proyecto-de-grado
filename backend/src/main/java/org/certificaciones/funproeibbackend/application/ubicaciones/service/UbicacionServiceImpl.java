package org.certificaciones.funproeibbackend.application.ubicaciones.service;

import org.certificaciones.funproeibbackend.application.ubicaciones.dto.CiudadResponse;
import org.certificaciones.funproeibbackend.application.ubicaciones.dto.PaisResponse;
import org.certificaciones.funproeibbackend.application.ubicaciones.usecase.UbicacionService;
import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import org.certificaciones.funproeibbackend.domain.model.Pais;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.domain.repository.PaisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UbicacionServiceImpl implements UbicacionService {

    private final PaisRepository paisRepository;
    private final CiudadRepository ciudadRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PaisResponse> listarPaises() {
        return paisRepository.findAllByOrderByNombreAsc().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CiudadResponse> listarCiudadesPorPais(Long idPais) {
        return ciudadRepository.findByPaisIdOrderByNombreAsc(idPais).stream()
                .map(this::mapToResponse)
                .toList();
    }

    private PaisResponse mapToResponse(Pais pais) {
        return PaisResponse.builder()
                .id(pais.getId())
                .nombre(pais.getNombre())
                .build();
    }

    private CiudadResponse mapToResponse(Ciudad ciudad) {
        return CiudadResponse.builder()
                .id(ciudad.getId())
                .nombre(ciudad.getNombre())
                .idPais(ciudad.getPais().getId())
                .nombrePais(ciudad.getPais().getNombre())
                .build();
    }
}
