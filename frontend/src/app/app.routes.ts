import { Routes } from '@angular/router';
import { adminGuard, authGuard, evaluadorGuard, permisoGuard, postulanteGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: '', loadComponent: () => import('./features/landing/landing').then(m => m.LandingComponent) },
  { path: 'programas/:id', loadComponent: () => import('./features/convocatoria/convocatoria-detalle').then(m => m.ConvocatoriaDetalleComponent) },
  { path: 'login', loadComponent: () => import('./features/auth/login').then(m => m.LoginComponent) },
  { path: 'registro', loadComponent: () => import('./features/auth/registro').then(m => m.RegistroComponent) },
  { path: 'verificar-correo', loadComponent: () => import('./features/auth/verificar-correo').then(m => m.VerificarCorreoComponent) },
  { path: 'olvide-password', loadComponent: () => import('./features/auth/olvide-password').then(m => m.OlvidePasswordComponent) },
  { path: 'restablecer-password', loadComponent: () => import('./features/auth/restablecer-password').then(m => m.RestablecerPasswordComponent) },
  {
    path: 'cambiar-password',
    canActivate: [authGuard],
    loadComponent: () => import('./features/auth/cambiar-password-obligatorio').then(m => m.CambiarPasswordObligatorioComponent),
  },

  {
    path: 'admin',
    canActivate: [adminGuard],
    loadComponent: () => import('./features/admin/admin-layout').then(m => m.AdminLayoutComponent),
    children: [
      { path: '', loadComponent: () => import('./features/admin/dashboard').then(m => m.AdminDashboardComponent) },
      { path: 'programas', loadComponent: () => import('./features/admin/programas-admin').then(m => m.ProgramasAdminComponent) },
      { path: 'programas/nuevo', loadComponent: () => import('./features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'programas/:id', loadComponent: () => import('./features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'postulantes', loadComponent: () => import('./features/admin/postulantes').then(m => m.PostulantesComponent) },
      { path: 'beneficiarios', loadComponent: () => import('./features/admin/beneficiarios').then(m => m.BeneficiariosComponent) },
      { path: 'beneficiarios/:id', loadComponent: () => import('./features/admin/ficha-beneficiario').then(m => m.FichaBeneficiarioComponent) },
      { path: 'postulaciones/:id', loadComponent: () => import('./features/admin/ficha-postulacion').then(m => m.FichaPostulacionComponent) },
      { path: 'evaluaciones', loadComponent: () => import('./features/admin/evaluaciones').then(m => m.EvaluacionesComponent) },
      { path: 'reportes', loadComponent: () => import('./features/admin/reportes').then(m => m.ReportesComponent) },
      { path: 'lista-negra', loadComponent: () => import('./features/admin/lista-negra').then(m => m.ListaNegraComponent) },
      { path: 'usuarios', loadComponent: () => import('./features/admin/usuarios-admin').then(m => m.UsuariosAdminComponent) },
      { path: 'usuarios/:id', loadComponent: () => import('./features/admin/ficha-usuario').then(m => m.FichaUsuarioComponent) },
      { path: 'perfil', loadComponent: () => import('./features/perfil/mi-perfil').then(m => m.MiPerfilComponent) },
    ],
  },

  {
    path: 'portal',
    canActivate: [postulanteGuard],
    loadComponent: () => import('./features/portal/portal-layout').then(m => m.PortalLayoutComponent),
    children: [
      { path: '', loadComponent: () => import('./features/portal/portal-programas').then(m => m.PortalProgramasComponent) },
      { path: 'mis-postulaciones', loadComponent: () => import('./features/portal/portal-mis-postulaciones').then(m => m.PortalMisPostulacionesComponent) },
      { path: 'mis-postulaciones/:id', loadComponent: () => import('./features/portal/portal-postulacion-detalle').then(m => m.PortalPostulacionDetalleComponent) },
      { path: 'perfil', loadComponent: () => import('./features/perfil/mi-perfil').then(m => m.MiPerfilComponent) },
    ],
  },

  {
    path: 'evaluador',
    canActivate: [evaluadorGuard],
    loadComponent: () => import('./features/evaluador/evaluador-layout').then(m => m.EvaluadorLayoutComponent),
    children: [
      { path: '', canActivate: [permisoGuard('EVALUACIONES_VER')], loadComponent: () => import('./features/admin/evaluaciones').then(m => m.EvaluacionesComponent) },
      { path: 'postulantes', canActivate: [permisoGuard('POSTULANTES_VER')], loadComponent: () => import('./features/admin/postulantes').then(m => m.PostulantesComponent) },
      { path: 'beneficiarios', canActivate: [permisoGuard('BENEFICIARIOS_VER')], loadComponent: () => import('./features/admin/beneficiarios').then(m => m.BeneficiariosComponent) },
      { path: 'beneficiarios/:id', canActivate: [permisoGuard('BENEFICIARIOS_VER')], loadComponent: () => import('./features/admin/ficha-beneficiario').then(m => m.FichaBeneficiarioComponent) },
      // Compartida por Postulantes/Beneficiarios/Evaluaciones (mismo endpoint en el backend);
      // basta con cualquiera de los tres _VER, igual que el propio backend lo permite.
      { path: 'postulaciones/:id', canActivate: [evaluadorGuard], loadComponent: () => import('./features/admin/ficha-postulacion').then(m => m.FichaPostulacionComponent) },
      { path: 'programas', canActivate: [permisoGuard('PROGRAMAS_VER')], loadComponent: () => import('./features/admin/programas-admin').then(m => m.ProgramasAdminComponent) },
      { path: 'programas/nuevo', canActivate: [permisoGuard('PROGRAMAS_EDITAR')], loadComponent: () => import('./features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'programas/:id', canActivate: [permisoGuard('PROGRAMAS_EDITAR')], loadComponent: () => import('./features/admin/programa-form').then(m => m.ProgramaFormComponent) },
      { path: 'reportes', canActivate: [permisoGuard('REPORTES_VER')], loadComponent: () => import('./features/admin/reportes').then(m => m.ReportesComponent) },
      { path: 'perfil', canActivate: [evaluadorGuard], loadComponent: () => import('./features/perfil/mi-perfil').then(m => m.MiPerfilComponent) },
    ],
  },

  { path: '**', redirectTo: '' },
];
