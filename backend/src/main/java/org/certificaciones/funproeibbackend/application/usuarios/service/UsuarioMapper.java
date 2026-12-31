package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.Permiso;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;

import java.time.LocalDate;
import java.time.Period;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Traduce la entidad a la respuesta de la API; también es el único lugar que resuelve los permisos por defecto.
final class UsuarioMapper {

    private UsuarioMapper() {
    }

    static UsuarioResponse mapToResponse(Usuario usuario) {
        Integer edad = null;
        if (usuario.getFechaNacimiento() != null) {
            edad = Period.between(usuario.getFechaNacimiento(), LocalDate.now()).getYears();
        }

        return UsuarioResponse.builder()
                .id(usuario.getId())
                .nombre(usuario.getNombre())
                .apellidoPaterno(usuario.getApellidoPaterno())
                .apellidoMaterno(usuario.getApellidoMaterno())
                .nombreCompleto(usuario.getNombreCompleto())
                .correo(usuario.getCorreo())
                .ci(usuario.getCi())
                .ciExtension(usuario.getCiExtension())
                .rol(usuario.getRol())
                .fechaRegistro(usuario.getFechaRegistro())
                .activo(usuario.getActivo())
                .emailVerificado(usuario.getEmailVerificado())
                .identidadVerificada(usuario.getIdentidadVerificada())
                .verificadaAutomaticamente(usuario.getVerificadaAutomaticamente())
                .debeCambiarPassword(usuario.getDebeCambiarPassword())
                .motivoCorreccion(usuario.getMotivoCorreccion())
                .correccionVence(usuario.getTokenCorreccionExpira())
                .permisos(permisosEfectivos(usuario))
                .programasAsignados(usuario.getRol() == RolUsuario.EVALUADOR ? Set.copyOf(usuario.getProgramasAsignados()) : Set.of())
                .genero(usuario.getGenero())
                .fechaNacimiento(usuario.getFechaNacimiento())
                .edad(edad)
                .autoidentificacionEtnica(usuario.getAutoidentificacionEtnica())
                .nivelEducativo(usuario.getNivelEducativo())
                .idCiudad(usuario.getCiudad() != null ? usuario.getCiudad().getId() : null)
                .ciudad(usuario.getCiudad() != null ? usuario.getCiudad().getNombre() : null)
                .idPais(usuario.getCiudad() != null && usuario.getCiudad().getPais() != null ? usuario.getCiudad().getPais().getId() : null)
                .pais(usuario.getCiudad() != null && usuario.getCiudad().getPais() != null ? usuario.getCiudad().getPais().getNombre() : null)
                .telefono(usuario.getTelefono())
                .estadoCivil(usuario.getEstadoCivil())
                .idCiudadNacimiento(usuario.getCiudadNacimiento() != null ? usuario.getCiudadNacimiento().getId() : null)
                .ciudadNacimiento(usuario.getCiudadNacimiento() != null ? usuario.getCiudadNacimiento().getNombre() : null)
                .idPaisNacimiento(usuario.getCiudadNacimiento() != null && usuario.getCiudadNacimiento().getPais() != null ? usuario.getCiudadNacimiento().getPais().getId() : null)
                .paisNacimiento(usuario.getCiudadNacimiento() != null && usuario.getCiudadNacimiento().getPais() != null ? usuario.getCiudadNacimiento().getPais().getNombre() : null)
                .provinciaNacimiento(usuario.getProvinciaNacimiento())
                .direccionDomicilio(usuario.getDireccionDomicilio())
                .carreras(List.copyOf(usuario.getCarreras()))
                .build();
    }

    // Set vacío = "nunca se configuró" => resuelve a los permisos por defecto (único lugar que decide esto: login y mapToResponse).
    static Set<Permiso> permisosEfectivos(Usuario usuario) {
        if (usuario.getRol() != RolUsuario.EVALUADOR) {
            return Set.of();
        }
        return usuario.getPermisos().isEmpty() ? PERMISOS_DEFAULT_EVALUADOR : usuario.getPermisos();
    }

    // A diferencia de permisosEfectivos, un conjunto vacío acá significa "sin restricción" (ve todos los programas), no tiene default.
    static Set<Long> programasAsignadosEfectivos(Usuario usuario) {
        return usuario.getRol() == RolUsuario.EVALUADOR ? usuario.getProgramasAsignados() : Set.of();
    }

    // Default histórico de EVALUADOR (ver y editar Postulantes/Beneficiarios/Evaluaciones, ver Reportes); Programas queda afuera a propósito.
    private static final Set<Permiso> PERMISOS_DEFAULT_EVALUADOR = EnumSet.of(
            Permiso.POSTULANTES_VER, Permiso.POSTULANTES_EDITAR,
            Permiso.BENEFICIARIOS_VER, Permiso.BENEFICIARIOS_EDITAR,
            Permiso.EVALUACIONES_VER, Permiso.EVALUACIONES_EDITAR,
            Permiso.REPORTES_VER);
}
