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

import cl.medcontrol.backend.dto.LoteMedicamentoRequest;
import cl.medcontrol.backend.dto.LoteMedicamentoResponse;
import cl.medcontrol.backend.service.LoteMedicamentoService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/lotes")
public class LoteMedicamentoController {

    private final LoteMedicamentoService loteService;

    public LoteMedicamentoController(
            LoteMedicamentoService loteService) {
        this.loteService = loteService;
    }

    // Listar lotes según los permisos del usuario.
    @GetMapping
    public ResponseEntity<List<LoteMedicamentoResponse>> listar(
            Principal principal) {

        return ResponseEntity.ok(
                loteService.listar(principal.getName())
        );
    }

    // Consultar un lote por su identificador.
    @GetMapping("/{id}")
    public ResponseEntity<LoteMedicamentoResponse> buscarPorId(
            @PathVariable Long id,
            Principal principal) {

        return ResponseEntity.ok(
                loteService.buscarPorId(id, principal.getName())
        );
    }

    // Registrar un nuevo lote.
    @PostMapping
    public ResponseEntity<LoteMedicamentoResponse> crear(
            @Valid @RequestBody LoteMedicamentoRequest datos,
            Principal principal) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(loteService.crear(datos, principal.getName()));
    }

    // Actualizar un lote existente.
    @PutMapping("/{id}")
    public ResponseEntity<LoteMedicamentoResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody LoteMedicamentoRequest datos,
            Principal principal) {

        return ResponseEntity.ok(
                loteService.actualizar(id, datos, principal.getName())
        );
    }

    // Eliminar un lote.
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(
            @PathVariable Long id,
            Principal principal) {

        loteService.eliminar(id, principal.getName());

        return ResponseEntity.noContent().build();
    }
}
