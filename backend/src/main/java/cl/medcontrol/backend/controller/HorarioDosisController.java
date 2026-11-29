
package cl.medcontrol.backend.controller;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.medcontrol.backend.model.HorarioDosis;
import cl.medcontrol.backend.service.HorarioDosisService;

@RestController
@RequestMapping("/api")
public class HorarioDosisController {

    private final HorarioDosisService horarioDosisService;

    public HorarioDosisController(
            HorarioDosisService horarioDosisService) {
        this.horarioDosisService = horarioDosisService;
    }

    @GetMapping(
        "/tratamiento-medicamentos/{tratamientoMedicamentoId}/horarios"
    )
    public ResponseEntity<List<HorarioDosis>> listar(
            @PathVariable Long tratamientoMedicamentoId,
            Principal principal) {

        return ResponseEntity.ok(
            horarioDosisService.listarPorTratamientoMedicamento(
                principal.getName(),
                tratamientoMedicamentoId
            )
        );
    }

    @PostMapping(
        "/tratamiento-medicamentos/{tratamientoMedicamentoId}/horarios"
    )
    public ResponseEntity<HorarioDosis> crear(
            @PathVariable Long tratamientoMedicamentoId,
            @RequestBody HorarioDosis datos,
            Principal principal) {

        HorarioDosis nuevo = horarioDosisService.crear(
            principal.getName(),
            tratamientoMedicamentoId,
            datos
        );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(nuevo);
    }

    @PutMapping("/horarios/{id}")
    public ResponseEntity<HorarioDosis> actualizar(
            @PathVariable Long id,
            @RequestBody HorarioDosis datos,
            Principal principal) {

        return ResponseEntity.ok(
            horarioDosisService.actualizar(
                principal.getName(),
                id,
                datos
            )
        );
    }

    @DeleteMapping("/horarios/{id}")
    public ResponseEntity<Void> desactivar(
            @PathVariable Long id,
            Principal principal) {

        horarioDosisService.desactivar(
            principal.getName(),
            id
        );

        return ResponseEntity.noContent().build();
    }
}
