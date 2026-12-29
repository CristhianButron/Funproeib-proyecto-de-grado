import { Provider } from '@angular/core';
import { CorreoRepository } from '../domain/repositories/correo.repository';
import { CorreoHttpRepository } from './http/repositories/correo.http-repository';
import { CriterioRepository } from '../domain/repositories/criterio.repository';
import { CriterioHttpRepository } from './http/repositories/criterio.http-repository';
import { DocumentoRepository } from '../domain/repositories/documento.repository';
import { DocumentoHttpRepository } from './http/repositories/documento.http-repository';
import { EvaluacionRepository } from '../domain/repositories/evaluacion.repository';
import { EvaluacionHttpRepository } from './http/repositories/evaluacion.http-repository';
import { ListaNegraRepository } from '../domain/repositories/listanegra.repository';
import { ListaNegraHttpRepository } from './http/repositories/listanegra.http-repository';
import { PostulacionRepository } from '../domain/repositories/postulacion.repository';
import { PostulacionHttpRepository } from './http/repositories/postulacion.http-repository';
import { PreguntaRepository, RespuestaRepository } from '../domain/repositories/pregunta.repository';
import { PreguntaHttpRepository, RespuestaHttpRepository } from './http/repositories/pregunta.http-repository';
import { ProgramaRepository } from '../domain/repositories/programa.repository';
import { ProgramaHttpRepository } from './http/repositories/programa.http-repository';
import { ReporteRepository } from '../domain/repositories/reporte.repository';
import { ReporteHttpRepository } from './http/repositories/reporte.http-repository';
import { ReqDocumentoRepository } from '../domain/repositories/reqdoc.repository';
import { ReqDocumentoHttpRepository } from './http/repositories/reqdoc.http-repository';
import { SeguimientoRepository } from '../domain/repositories/seguimiento.repository';
import { SeguimientoHttpRepository } from './http/repositories/seguimiento.http-repository';
import { UbicacionRepository } from '../domain/repositories/ubicacion.repository';
import { UbicacionHttpRepository } from './http/repositories/ubicacion.http-repository';
import { UsuarioRepository } from '../domain/repositories/usuario.repository';
import { UsuarioHttpRepository } from './http/repositories/usuario.http-repository';
import { SesionRepository } from '../domain/repositories/sesion.repository';
import { SesionLocalStorageRepository } from './storage/sesion.local-storage-repository';

// Único lugar que une cada contrato del dominio con su implementación concreta.
export function provideInfraestructura(): Provider[] {
  return [
    { provide: CorreoRepository, useClass: CorreoHttpRepository },
    { provide: CriterioRepository, useClass: CriterioHttpRepository },
    { provide: DocumentoRepository, useClass: DocumentoHttpRepository },
    { provide: EvaluacionRepository, useClass: EvaluacionHttpRepository },
    { provide: ListaNegraRepository, useClass: ListaNegraHttpRepository },
    { provide: PostulacionRepository, useClass: PostulacionHttpRepository },
    { provide: PreguntaRepository, useClass: PreguntaHttpRepository },
    { provide: RespuestaRepository, useClass: RespuestaHttpRepository },
    { provide: ProgramaRepository, useClass: ProgramaHttpRepository },
    { provide: ReporteRepository, useClass: ReporteHttpRepository },
    { provide: ReqDocumentoRepository, useClass: ReqDocumentoHttpRepository },
    { provide: SeguimientoRepository, useClass: SeguimientoHttpRepository },
    { provide: UbicacionRepository, useClass: UbicacionHttpRepository },
    { provide: UsuarioRepository, useClass: UsuarioHttpRepository },
    { provide: SesionRepository, useClass: SesionLocalStorageRepository },
  ];
}
