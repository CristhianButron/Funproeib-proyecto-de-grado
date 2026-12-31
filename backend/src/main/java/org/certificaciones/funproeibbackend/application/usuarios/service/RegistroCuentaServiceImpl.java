package org.certificaciones.funproeibbackend.application.usuarios.service;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioRegistroRequest;
import org.certificaciones.funproeibbackend.application.usuarios.dto.UsuarioResponse;
import org.certificaciones.funproeibbackend.application.usuarios.usecase.RegistroCuentaService;
import org.certificaciones.funproeibbackend.application.port.AlmacenamientoArchivos;
import org.certificaciones.funproeibbackend.application.port.CodificadorContrasena;
import org.certificaciones.funproeibbackend.application.port.EmailService;
import org.certificaciones.funproeibbackend.application.port.SolicitudLecturaCarnet;
import org.certificaciones.funproeibbackend.domain.exception.BusinessException;
import org.certificaciones.funproeibbackend.domain.exception.ResourceNotFoundException;
import org.certificaciones.funproeibbackend.domain.model.Ciudad;
import org.certificaciones.funproeibbackend.domain.model.Usuario;
import org.certificaciones.funproeibbackend.domain.model.enums.RolUsuario;
import org.certificaciones.funproeibbackend.domain.repository.CiudadRepository;
import org.certificaciones.funproeibbackend.domain.repository.UsuarioRepository;
import org.certificaciones.funproeibbackend.domain.validation.CorreoDesechableValidator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

// Autorregistro del postulante: datos, fotos del carnet y verificación del correo.
@Service
@RequiredArgsConstructor
public class RegistroCuentaServiceImpl implements RegistroCuentaService {

    private static final int HORAS_VALIDEZ_TOKEN_VERIFICACION = 24;

    private final UsuarioRepository usuarioRepository;
    private final CiudadRepository ciudadRepository;
    private final CodificadorContrasena codificadorContrasena;
    private final EmailService emailService;
    private final AlmacenamientoArchivos almacenamiento;
    private final SolicitudLecturaCarnet lecturaCarnet;

    @Override
    @Transactional
    public UsuarioResponse registrar(UsuarioRegistroRequest request, ArchivoSubido carnetAnverso, ArchivoSubido carnetReverso) {
        FotosCarnet.validar(carnetAnverso, "anverso");
        FotosCarnet.validar(carnetReverso, "reverso");

        if (usuarioRepository.existsByCorreo(request.getCorreo())) {
            throw new BusinessException("Ya existe un usuario registrado con ese correo");
        }
        if (CorreoDesechableValidator.esDesechable(request.getCorreo())) {
            throw new BusinessException("No se aceptan correos de proveedores de buzón temporal. "
                    + "Usa un correo personal o institucional válido.");
        }
        if (usuarioRepository.existsByCi(request.getCi())) {
            throw new BusinessException("Ya existe un usuario registrado con ese CI");
        }
        DatosPersonales.validarCarrerasRequeridas(request.getNivelEducativo(), request.getCarreras());

        Ciudad ciudad = ciudadRepository.findById(request.getIdCiudad())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad no encontrada con id: " + request.getIdCiudad()));
        Ciudad ciudadNacimiento = ciudadRepository.findById(request.getIdCiudadNacimiento())
                .orElseThrow(() -> new ResourceNotFoundException("Ciudad de nacimiento no encontrada con id: " + request.getIdCiudadNacimiento()));

        String contrasenaTemporal = ContrasenaTemporal.generar();

        Usuario usuario = Usuario.builder()
                .nombre(DatosPersonales.mayus(request.getNombre()))
                .apellidoPaterno(DatosPersonales.mayus(request.getApellidoPaterno()))
                .apellidoMaterno(DatosPersonales.mayus(request.getApellidoMaterno()))
                .correo(request.getCorreo())
                .contrasenaHash(codificadorContrasena.codificar(contrasenaTemporal))
                .ci(request.getCi())
                .ciExtension(DatosPersonales.mayus(request.getCiExtension()))
                .rol(RolUsuario.POSTULANTE)
                .fechaRegistro(LocalDate.now())
                .activo(true)
                .emailVerificado(false)
                .tokenVerificacion(UUID.randomUUID().toString())
                .tokenVerificacionExpira(LocalDateTime.now().plusHours(HORAS_VALIDEZ_TOKEN_VERIFICACION))
                .debeCambiarPassword(true)
                .genero(request.getGenero())
                .fechaNacimiento(request.getFechaNacimiento())
                .autoidentificacionEtnica(DatosPersonales.mayus(request.getAutoidentificacionEtnica()))
                .nivelEducativo(request.getNivelEducativo())
                .ciudad(ciudad)
                .telefono(request.getTelefono())
                .estadoCivil(request.getEstadoCivil())
                .ciudadNacimiento(ciudadNacimiento)
                .provinciaNacimiento(DatosPersonales.mayus(request.getProvinciaNacimiento()))
                .direccionDomicilio(DatosPersonales.mayus(request.getDireccionDomicilio()))
                .carreras(DatosPersonales.mayus(request.getCarreras()))
                .build();

        Usuario guardado = usuarioRepository.save(usuario);

        guardado.setRutaCarnetAnverso(FotosCarnet.guardar(almacenamiento, guardado.getId(), "anverso", carnetAnverso));
        guardado.setRutaCarnetReverso(FotosCarnet.guardar(almacenamiento, guardado.getId(), "reverso", carnetReverso));
        guardado = usuarioRepository.save(guardado);
        lecturaCarnet.solicitar(guardado.getId());

        emailService.enviarVerificacionCuenta(guardado.getCorreo(), guardado.getNombre(), guardado.getTokenVerificacion(), contrasenaTemporal);

        return UsuarioMapper.mapToResponse(guardado);
    }

    @Override
    @Transactional
    public void verificarCorreo(String token) {
        Usuario usuario = usuarioRepository.findByTokenVerificacion(token)
                .orElseThrow(() -> new BusinessException("El enlace de verificación no es válido"));

        if (Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            return;
        }
        if (usuario.getTokenVerificacionExpira() == null || usuario.getTokenVerificacionExpira().isBefore(LocalDateTime.now())) {
            throw new BusinessException("El enlace de verificación expiró. Solicita uno nuevo.");
        }

        usuario.setEmailVerificado(true);
        usuario.setTokenVerificacion(null);
        usuario.setTokenVerificacionExpira(null);
        usuarioRepository.save(usuario);
    }

    @Override
    @Transactional
    public void reenviarVerificacion(String correo) {
        Usuario usuario = usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new BusinessException("No existe una cuenta registrada con ese correo"));

        if (Boolean.TRUE.equals(usuario.getEmailVerificado())) {
            throw new BusinessException("Esta cuenta ya fue verificada, puedes iniciar sesión");
        }

        String contrasenaTemporal = ContrasenaTemporal.generar();
        usuario.setContrasenaHash(codificadorContrasena.codificar(contrasenaTemporal));
        usuario.setTokenVerificacion(UUID.randomUUID().toString());
        usuario.setTokenVerificacionExpira(LocalDateTime.now().plusHours(HORAS_VALIDEZ_TOKEN_VERIFICACION));
        usuarioRepository.save(usuario);

        emailService.enviarVerificacionCuenta(usuario.getCorreo(), usuario.getNombre(), usuario.getTokenVerificacion(), contrasenaTemporal);
    }
}
