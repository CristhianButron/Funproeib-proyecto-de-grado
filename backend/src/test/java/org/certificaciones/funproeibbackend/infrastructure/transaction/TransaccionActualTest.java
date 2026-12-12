package org.certificaciones.funproeibbackend.infrastructure.transaction;

import org.certificaciones.funproeibbackend.infrastructure.storage.AlmacenamientoArchivosLocal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.TransactionDefinition;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

@DisplayName("Correos y archivos siguen la suerte de la transacción")
class TransaccionActualTest {

    @TempDir Path carpeta;

    private final TransactionTemplate transaccion = new TransactionTemplate(new AbstractPlatformTransactionManager() {
        @Override protected Object doGetTransaction() { return new Object(); }
        @Override protected void doBegin(Object t, TransactionDefinition d) { }
        @Override protected void doCommit(DefaultTransactionStatus s) { }
        @Override protected void doRollback(DefaultTransactionStatus s) { }
    });

    private void enTransaccion(boolean revertir, Runnable accion) {
        transaccion.executeWithoutResult(estado -> {
            accion.run();
            if (revertir) {
                estado.setRollbackOnly();
            }
        });
    }

    @Test
    @DisplayName("La acción corre después de confirmar, nunca durante, y no corre si se revierte")
    void alConfirmar() {
        List<String> orden = new ArrayList<>();
        enTransaccion(false, () -> {
            TransaccionActual.alConfirmar("correo", () -> orden.add("correo"));
            orden.add("guardado");
        });
        enTransaccion(true, () -> TransaccionActual.alConfirmar("correo", () -> orden.add("no debe salir")));
        assertThat(orden).containsExactly("guardado", "correo");
    }

    @Test
    @DisplayName("Si el correo falla tras confirmar, la operación no se pierde")
    void falloPosterior_noSePropaga() {
        assertThatCode(() -> enTransaccion(false, () -> TransaccionActual.alConfirmar("correo", () -> {
            throw new IllegalStateException("SMTP caído");
        }))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Un archivo guardado se quita si se revierte, y uno eliminado se conserva")
    void archivos_alRevertir() {
        var almacenamiento = new AlmacenamientoArchivosLocal(carpeta.toString());
        almacenamiento.guardar("a", "viejo.txt", new byte[]{1}, "error");

        enTransaccion(true, () -> {
            almacenamiento.guardar("a", "nuevo.txt", new byte[]{1}, "error");
            almacenamiento.eliminar("a/viejo.txt", "error");
        });
        assertThat(carpeta.resolve("a/nuevo.txt")).doesNotExist();
        assertThat(carpeta.resolve("a/viejo.txt")).exists();

        enTransaccion(false, () -> almacenamiento.eliminar("a/viejo.txt", "error"));
        assertThat(carpeta.resolve("a/viejo.txt")).doesNotExist();
    }
}
