
package cl.medcontrol.backend.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

@Component
public class GeneradorDosisProgramado {

    private final GeneradorDosisService generadorDosisService;

    public GeneradorDosisProgramado(
            GeneradorDosisService generadorDosisService) {

        this.generadorDosisService = generadorDosisService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void generarAlIniciar() {

        int generadas =
                generadorDosisService.generarProximos30Dias();

        System.out.println(
                "MedControl: dosis generadas al iniciar: " + generadas
        );
    }

    @Scheduled(
            cron = "0 5 0 * * *",
            zone = "America/Santiago"
    )
    public void generarDiariamente() {

        int generadas =
                generadorDosisService.generarProximos30Dias();

        System.out.println(
                "MedControl: dosis generadas automáticamente: " + generadas
        );
    }
}
