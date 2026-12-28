package org.certificaciones.funproeibbackend.application.reportes.usecase;


import org.certificaciones.funproeibbackend.application.reportes.dto.BeneficiarioReporteResponse;
import org.certificaciones.funproeibbackend.application.reportes.dto.ReporteBeneficiariosFiltro;
import java.util.List;

public interface ReporteService {
    List<BeneficiarioReporteResponse> listarBeneficiarios(ReporteBeneficiariosFiltro filtro);
}
