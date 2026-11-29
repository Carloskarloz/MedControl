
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

import cl.medcontrol.backend.model.Tratamiento;
import cl.medcontrol.backend.service.TratamientoService;

@RestController
@RequestMapping("/api/tratamientos")
public class TratamientoController {

    private final TratamientoService tratamientoService;

    public TratamientoController(
            TratamientoService tratamientoService) {
        this.tratamientoService = tratamientoService;
    }

    @GetMapping
    public ResponseEntity<List<Tratamiento>> listarTodos() {
        return ResponseEntity.ok(
            tratamientoService.listarTodos()
        );
    }

    @GetMapping("/me")
    public ResponseEntity<List<Tratamiento>> listarPropios(
            Principal principal) {
        return ResponseEntity.ok(
            tratamientoService.listarPropios(principal.getName())
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tratamiento> buscarPorId(
            @PathVariable Long id) {
        return tratamientoService.buscarPorId(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Tratamiento> crear(
            @RequestBody Tratamiento tratamiento,
            Principal principal) {

        Tratamiento nuevo = tratamientoService.guardar(
            principal.getName(),
            tratamiento
        );

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(nuevo);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Tratamiento> actualizar(
            @PathVariable Long id,
            @RequestBody Tratamiento tratamiento,
            Principal principal) {

        return tratamientoService.actualizarPropio(
                principal.getName(),
                id,
                tratamiento
            )
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id) {

        if (!tratamientoService.eliminar(id)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }
}
