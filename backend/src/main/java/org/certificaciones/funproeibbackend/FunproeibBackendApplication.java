package org.certificaciones.funproeibbackend;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FunproeibBackendApplication {

    public static void main(String[] args) {
        // Los servidores de despliegue corren en UTC: sin esto, "hoy" cambiaría a las 20:00 de Bolivia.
        TimeZone.setDefault(TimeZone.getTimeZone("America/La_Paz"));
        SpringApplication.run(FunproeibBackendApplication.class, args);
    }

}
