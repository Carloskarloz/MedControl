package cl.medcontrol.backend.controller;

import java.security.Principal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import cl.medcontrol.backend.service.HorarioDosisService;

@RestController
@RequestMapping("/api/tratamiento-medicamentos")
public class SeguimientoMedicamentoController {

    private final HorarioDosisService horarioService;

    public SeguimientoMedicamentoController(
            HorarioDosisService horarioService) {
        this.horarioService = horarioService;
    }

    @PostMapping("/{id}/finalizar")
    public ResponseEntity<Void> finalizar(
            @PathVariable Long id,
            Principal principal) {

        horarioService.finalizarSeguimiento(
            principal.getName(), id
        );

        return ResponseEntity.noContent().build();
    }
}