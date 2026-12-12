export interface DetalleEvaluacionRequest {
  idCriterio: number;
  puntaje: number;
}

export interface EvaluacionRequest {
  idPostulacion: number;
  observaciones?: string;
  detalles: DetalleEvaluacionRequest[];
}
