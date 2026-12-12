package org.certificaciones.funproeibbackend.presentation.controller;

import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoDescargable;
import org.certificaciones.funproeibbackend.application.comun.dto.ArchivoSubido;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.MalformedURLException;

// Traduce entre los tipos de archivo de Spring MVC y los de la capa de aplicación.
final class ArchivoWebMapper {

    private ArchivoWebMapper() {
    }

    static ArchivoSubido aArchivoSubido(MultipartFile archivo) {
        String nombre = archivo.getOriginalFilename();
        try {
            return new ArchivoSubido(nombre == null ? "" : StringUtils.cleanPath(nombre), archivo.getBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo subido", e);
        }
    }

    static ResponseEntity<Resource> aRespuesta(ArchivoDescargable archivo) {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(archivo.getContentType()))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + archivo.getNombreArchivo() + "\"")
                    .body(new UrlResource(archivo.getUbicacion()));
        } catch (MalformedURLException e) {
            throw new UncheckedIOException("No se pudo leer el archivo", e);
        }
    }
}
