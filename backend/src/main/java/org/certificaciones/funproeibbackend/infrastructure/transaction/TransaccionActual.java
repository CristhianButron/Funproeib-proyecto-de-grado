package org.certificaciones.funproeibbackend.infrastructure.transaction;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

// Ata a la transacción en curso los efectos que la base de datos no puede deshacer: correos y archivos.
public final class TransaccionActual {

    private static final Logger log = LoggerFactory.getLogger(TransaccionActual.class);

    private TransaccionActual() {
    }

    /** Ejecuta la acción solo si la transacción se confirma; un fallo se registra, pero ya no pierde lo guardado. */
    public static void alConfirmar(String descripcion, Runnable accion) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            accion.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                intentar(descripcion, accion);
            }
        });
    }

    /** Ejecuta la acción solo si la transacción se revierte. */
    public static void alRevertir(String descripcion, Runnable accion) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    intentar(descripcion, accion);
                }
            }
        });
    }

    private static void intentar(String descripcion, Runnable accion) {
        try {
            accion.run();
        } catch (RuntimeException e) {
            log.error("Los datos quedaron guardados, pero falló una tarea posterior: {}", descripcion, e);
        }
    }
}
