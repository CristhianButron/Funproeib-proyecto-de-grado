package org.certificaciones.funproeibbackend.application.programas.usecase;


import org.certificaciones.funproeibbackend.application.programas.dto.ProgramaRequest;
import org.certificaciones.funproeibbackend.application.programas.dto.ProgramaResponse;
import java.util.List;

public interface ProgramaService {
    ProgramaResponse crear(ProgramaRequest request);
    ProgramaResponse obtenerPorId(Long id);
    List<ProgramaResponse> listarTodos();
    ProgramaResponse actualizar(Long id, ProgramaRequest request);
    ProgramaResponse cambiarEstado(Long id, String nuevoEstado);
    int cerrarProgramasFinalizados();
}