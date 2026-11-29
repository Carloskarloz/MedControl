package cl.medcontrol.backend.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.medcontrol.backend.model.Alerta;
import cl.medcontrol.backend.service.AlertaService;

@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final AlertaService alertaService;

    public AlertaController(AlertaService alertaService) {
        this.alertaService = alertaService;
    }

    // =====================================================
    // ALERTAS PARA PACIENTES
    // =====================================================

    @GetMapping("/me")
    public List<Alerta> listarMisAlertas(Principal principal) {
        return alertaService.listarAlertas(principal.getName());
    }

    @GetMapping("/me/no-leidas")
    public List<Alerta> listarMisAlertasNoLeidas(Principal principal) {
        return alertaService.listarNoLeidas(principal.getName());
    }

    @GetMapping("/me/count")
    public long contarMisAlertasNoLeidas(Principal principal) {
        return alertaService.contarNoLeidas(principal.getName());
    }

    @PutMapping("/{id}/leida")
    public Alerta marcarComoLeida(
            @PathVariable Long id,
            Principal principal) {

        return alertaService.marcarComoLeida(
                principal.getName(),
                id
        );
    }

    // =====================================================
    // ALERTAS PARA FARMACIAS
    // =====================================================

    @GetMapping("/farmacia/me")
    public List<Alerta> listarMisAlertasFarmacia(
            Principal principal) {

        return alertaService.listarAlertasFarmacia(
                principal.getName()
        );
    }

    @GetMapping("/farmacia/me/no-leidas")
    public List<Alerta> listarMisAlertasFarmaciaNoLeidas(
            Principal principal) {

        return alertaService.listarNoLeidasFarmacia(
                principal.getName()
        );
    }

    @GetMapping("/farmacia/me/count")
    public long contarMisAlertasFarmaciaNoLeidas(
            Principal principal) {

        return alertaService.contarNoLeidasFarmacia(
                principal.getName()
        );
    }

    @PutMapping("/farmacia/{id}/leida")
    public Alerta marcarComoLeidaFarmacia(
            @PathVariable Long id,
            Principal principal) {

        return alertaService.marcarComoLeidaFarmacia(
                principal.getName(),
                id
        );
    }
}
