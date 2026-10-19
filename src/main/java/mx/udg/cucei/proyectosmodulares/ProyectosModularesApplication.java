package mx.udg.cucei.proyectosmodulares;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
// Push notifications are sent in the background (ExpoPushService)
@EnableAsync
public class ProyectosModularesApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProyectosModularesApplication.class, args);
    }

}
