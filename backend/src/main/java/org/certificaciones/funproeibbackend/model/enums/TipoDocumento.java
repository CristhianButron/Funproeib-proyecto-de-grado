package org.certificaciones.funproeibbackend.model.enums;

// PDF, WORD y PNG son los tres formatos de archivo que un ReqDocumento puede
// pedir (uno solo por requisito, ver ReqDocumento.tipoPermitido): el
// postulante solo puede subir el formato elegido por el admin para ese
// requisito en concreto (ver DocumentoServiceImpl.subirArchivo). ENLACE no es
// un archivo: es una URL que el postulante pega directamente.
public enum TipoDocumento {
    PDF, WORD, PNG, ENLACE
}
