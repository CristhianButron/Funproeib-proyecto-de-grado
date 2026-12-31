package org.certificaciones.funproeibbackend.application.reportes.usecase;

import org.certificaciones.funproeibbackend.application.reportes.dto.ConfiguracionReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.OpcionesReporte;
import org.certificaciones.funproeibbackend.application.reportes.dto.TablaReporte;

public interface ReporteService {

    OpcionesReporte opciones();

    TablaReporte generar(ConfiguracionReporte configuracion);
}
