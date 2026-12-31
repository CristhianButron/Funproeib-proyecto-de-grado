import { Routes } from '@angular/router';
import { adminGuard, authGuard, evaluadorGuard, permisoGuard, postulanteGuard } from './presentation/guards/auth.guard';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./presentation/features/landing/landing').then(m => m.LandingComponent) },
  { path: 'programas/:id', loadComponent: () => import('./presentation/features/convocatoria/convocatoria-detalle').then(m => m.ConvocatoriaDetalleComponent) },
  { path: 'login', loadComponent: () => import('./presentation/features/auth/login').then(m => m.LoginComponent) },
  { path: 'registro', loadComponent: () => import('./presentation/features/auth/registro').then(m => m.RegistroComponent) },
  { path: 'verificar-correo', loadComponent: () => import('./presentation/features/auth/verificar-correo').then(m => m.VerificarCorreoComponent) },
  { path: 'olvide-password', loadComponent: () => import('./presentation/features/auth/olvide-password').then(m => m.OlvidePasswordComponent) },
  { path: 'restablecer-password', loadComponent: () => import('./presentation/features/auth/restablecer-password').then(m => m.RestablecerPasswordComponent) },
  { path: 'corregir-carnet', loadComponent: () => import('./presentation/features/auth/corregir-carnet').then(m => m.CorregirCarnetComponent) },
  {
    path: 'cambiar-password',
    canActivate: [authGuard],
    loadComponent: () => import('./presentation/features/auth/cambiar-password-obligatorio').then(m => m.CambiarPasswordObligatorioComponent),
  },

  {
    path: 'admin',
    canActivate: [adminGuard],
    loadComponent: () => import('./presentation/features/admin/admin-layout').then(m => m.AdminLayoutComponent),
    children: [
      { path: '', loadComponent: () => import('./presentation/features/admin/dashboard').then(m => m.AdminDashboardComponent) },
      { path: 'programas', loadComponent: () => import('./presentation/features/admin/programas-admin').then(m => m.ProgramasAdminComponent) },
      { path: 'programas/nuevo', loadComponent: () => import('./presentation/features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'programas/:id', loadComponent: () => import('./presentation/features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'postulantes', loadComponent: () => import('./presentation/features/admin/postulantes').then(m => m.PostulantesComponent) },
      { path: 'documentos', loadComponent: () => import('./presentation/features/admin/documentos').then(m => m.DocumentosComponent) },
      { path: 'beneficiarios', loadComponent: () => import('./presentation/features/admin/beneficiarios').then(m => m.BeneficiariosComponent) },
      { path: 'beneficiarios/:id', loadComponent: () => import('./presentation/features/admin/ficha-beneficiario').then(m => m.FichaBeneficiarioComponent) },
      { path: 'postulaciones/:id', loadComponent: () => import('./presentation/features/admin/ficha-postulacion').then(m => m.FichaPostulacionComponent) },
      { path: 'expediente/:idUsuario', loadComponent: () => import('./presentation/features/admin/expediente').then(m => m.ExpedienteComponent) },
      { path: 'evaluaciones', loadComponent: () => import('./presentation/features/admin/evaluaciones').then(m => m.EvaluacionesComponent) },
      { path: 'reportes', loadComponent: () => import('./presentation/features/admin/reportes').then(m => m.ReportesComponent) },
      { path: 'correos', loadComponent: () => import('./presentation/features/admin/correos').then(m => m.CorreosComponent) },
      { path: 'configuracion', loadComponent: () => import('./presentation/features/admin/configuracion').then(m => m.ConfiguracionComponent) },
      { path: 'configuracion/criterios', loadComponent: () => import('./presentation/features/admin/criterios-pagina').then(m => m.CriteriosPaginaComponent) },
      { path: 'lista-negra', loadComponent: () => import('./presentation/features/admin/lista-negra').then(m => m.ListaNegraComponent) },
      { path: 'usuarios', loadComponent: () => import('./presentation/features/admin/usuarios-admin').then(m => m.UsuariosAdminComponent) },
      { path: 'usuarios/:id', loadComponent: () => import('./presentation/features/admin/ficha-usuario').then(m => m.FichaUsuarioComponent) },
      { path: 'perfil', loadComponent: () => import('./presentation/features/perfil/mi-perfil').then(m => m.MiPerfilComponent) },
    ],
  },

  {
    path: 'portal',
    canActivate: [postulanteGuard],
    loadComponent: () => import('./presentation/features/portal/portal-layout').then(m => m.PortalLayoutComponent),
    children: [
      { path: '', loadComponent: () => import('./presentation/features/portal/portal-programas').then(m => m.PortalProgramasComponent) },
      { path: 'mis-postulaciones', loadComponent: () => import('./presentation/features/portal/portal-mis-postulaciones').then(m => m.PortalMisPostulacionesComponent) },
      { path: 'programas-realizados', loadComponent: () => import('./presentation/features/portal/portal-programas-realizados').then(m => m.PortalProgramasRealizadosComponent) },
      { path: 'mis-postulaciones/:id', loadComponent: () => import('./presentation/features/portal/portal-postulacion-detalle').then(m => m.PortalPostulacionDetalleComponent) },
      { path: 'perfil', loadComponent: () => import('./presentation/features/perfil/mi-perfil').then(m => m.MiPerfilComponent) },
    ],
  },

  {
    path: 'evaluador',
    canActivate: [evaluadorGuard],
    loadComponent: () => import('./presentation/features/evaluador/evaluador-layout').then(m => m.EvaluadorLayoutComponent),
    children: [
      { path: '', canActivate: [permisoGuard('EVALUACIONES_VER')], loadComponent: () => import('./presentation/features/admin/evaluaciones').then(m => m.EvaluacionesComponent) },
      { path: 'postulantes', canActivate: [permisoGuard('POSTULANTES_VER')], loadComponent: () => import('./presentation/features/admin/postulantes').then(m => m.PostulantesComponent) },
      { path: 'documentos', canActivate: [permisoGuard('POSTULANTES_VER')], loadComponent: () => import('./presentation/features/admin/documentos').then(m => m.DocumentosComponent) },
      { path: 'beneficiarios', canActivate: [permisoGuard('BENEFICIARIOS_VER')], loadComponent: () => import('./presentation/features/admin/beneficiarios').then(m => m.BeneficiariosComponent) },
      { path: 'beneficiarios/:id', canActivate: [permisoGuard('BENEFICIARIOS_VER')], loadComponent: () => import('./presentation/features/admin/ficha-beneficiario').then(m => m.FichaBeneficiarioComponent) },
      // Compartida por Postulantes/Beneficiarios/Evaluaciones (mismo endpoint); basta con cualquiera de los tres _VER.
      { path: 'postulaciones/:id', canActivate: [evaluadorGuard], loadComponent: () => import('./presentation/features/admin/ficha-postulacion').then(m => m.FichaPostulacionComponent) },
      { path: 'expediente/:idUsuario', canActivate: [evaluadorGuard], loadComponent: () => import('./presentation/features/admin/expediente').then(m => m.ExpedienteComponent) },
      { path: 'programas', canActivate: [permisoGuard('PROGRAMAS_VER')], loadComponent: () => import('./presentation/features/admin/programas-admin').then(m => m.ProgramasAdminComponent) },
      { path: 'programas/nuevo', canActivate: [permisoGuard('PROGRAMAS_EDITAR')], loadComponent: () => import('./presentation/features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'programas/:id', canActivate: [permisoGuard('PROGRAMAS_EDITAR')], loadComponent: () => import('./presentation/features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'reportes', canActivate: [permisoGuard('REPORTES_VER')], loadComponent: () => import('./presentation/features/admin/reportes').then(m => m.ReportesComponent) },
      { path: 'perfil', canActivate: [evaluadorGuard], loadComponent: () => import('./presentation/features/perfil/mi-perfil').then(m => m.MiPerfilComponent) },
    ],
  },

  { path: '**', redirectTo: '' },
];
