package org.certificaciones.funproeibbackend.service;

import org.certificaciones.funproeibbackend.dto.ActualizarAprovechamientoItem;
import org.certificaciones.funproeibbackend.dto.ImportarPostulanteRequest;
import org.certificaciones.funproeibbackend.dto.ImportarProgramaRequest;

import java.util.List;

public interface ImportacionService {
    Long crearProgramaHistorico(ImportarProgramaRequest request);
    int importarPostulantes(List<ImportarPostulanteRequest> items);
    int actualizarAprovechamiento(List<ActualizarAprovechamientoItem> items);
}
