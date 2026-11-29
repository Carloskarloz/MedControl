package cl.medcontrol.backend.service;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class AlertaGeneradorProgramado {

    private final AlertaService alertaService;

    public AlertaGeneradorProgramado(
            AlertaService alertaService) {

        this.alertaService = alertaService;
    }

    // Generar alertas cuando MedControl inicia.
    @EventListener(ApplicationReadyEvent.class)
    public void generarAlIniciar() {

        int alertasDosis =
                alertaService.generarAlertasDosisAtrasadas();

        int alertasInventario =
                alertaService.generarAlertasInventario();

        System.out.println(
                "MedControl: alertas de dosis atrasadas al iniciar: "
                        + alertasDosis
        );

        System.out.println(
                "MedControl: alertas de inventario al iniciar: "
                        + alertasInventario
        );
    }

    // Revisar nuevamente cada cinco minutos.
    @Scheduled(
            fixedDelay = 300000,
            initialDelay = 300000
    )
    public void generarPeriodicamente() {

        int alertasDosis =
                alertaService.generarAlertasDosisAtrasadas();

        int alertasInventario =
                alertaService.generarAlertasInventario();

        if (alertasDosis > 0) {
            System.out.println(
                    "MedControl: nuevas alertas de dosis atrasadas: "
                            + alertasDosis
            );
        }

        if (alertasInventario > 0) {
            System.out.println(
                    "MedControl: nuevas alertas de inventario: "
                            + alertasInventario
            );
        }
    }
}
