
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

import cl.medcontrol.backend.model.TratamientoMedicamento;
import cl.medcontrol.backend.service.TratamientoMedicamentoService;

@RestController
@RequestMapping("/api")
public class TratamientoMedicamentoController {

    private final TratamientoMedicamentoService service;

    public TratamientoMedicamentoController(
            TratamientoMedicamentoService service) {
        this.service = service;
    }

    @GetMapping("/tratamientos/{tratamientoId}/medicamentos")
    public ResponseEntity<List<TratamientoMedicamento>> listar(
            @PathVariable Long tratamientoId,
            Principal principal) {

        return ResponseEntity.ok(
                service.listarPorTratamiento(
                        principal.getName(),
                        tratamientoId
                )
        );
    }

    @PostMapping("/tratamientos/{tratamientoId}/medicamentos")
    public ResponseEntity<TratamientoMedicamento> agregar(
            @PathVariable Long tratamientoId,
            @RequestBody TratamientoMedicamento datos,
            Principal principal) {

        TratamientoMedicamento nuevo = service.agregar(
                principal.getName(),
                tratamientoId,
                datos
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(nuevo);
    }

    @PutMapping("/tratamiento-medicamentos/{id}")
    public ResponseEntity<TratamientoMedicamento> actualizar(
            @PathVariable Long id,
            @RequestBody TratamientoMedicamento datos,
            Principal principal) {

        return service.actualizar(
                principal.getName(),
                id,
                datos
        )
        .map(ResponseEntity::ok)
        .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/tratamiento-medicamentos/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            Principal principal) {

        if (!service.eliminar(principal.getName(), id)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }
}
