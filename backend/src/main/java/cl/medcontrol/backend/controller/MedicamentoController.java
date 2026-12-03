package cl.medcontrol.backend.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.medcontrol.backend.dto.MedicamentoDisponibleResponse;
import cl.medcontrol.backend.model.Medicamento;
import cl.medcontrol.backend.service.MedicamentoService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/medicamentos")
public class MedicamentoController {

    private final MedicamentoService medicamentoService;

    public MedicamentoController(MedicamentoService medicamentoService) {
        this.medicamentoService = medicamentoService;
    }

    // Listar todos los medicamentos
    @GetMapping
    public List<Medicamento> listarTodos() {
        return medicamentoService.listarTodos();
    }

    // Listar medicamentos disponibles para pacientes
    @GetMapping("/disponibles")
    public List<MedicamentoDisponibleResponse> listarDisponiblesParaPaciente() {
        return medicamentoService.listarDisponiblesParaPaciente();
    }

    // Listar medicamentos con stock bajo (10 unidades o menos)
    @GetMapping("/stock-bajo")
    public List<Medicamento> listarStockBajo() {
        return medicamentoService.listarStockBajo();
    }

    // Listar medicamentos próximos a vencer (dentro de 30 días)
    @GetMapping("/proximos-a-vencer")
    public List<Medicamento> listarProximosAVencer() {
        return medicamentoService.listarProximosAVencer();
    }

    // Listar medicamentos vencidos
    @GetMapping("/vencidos")
    public List<Medicamento> listarVencidos() {
        return medicamentoService.listarVencidos();
    }

    // Buscar medicamento por ID
    @GetMapping("/{id}")
    public ResponseEntity<Medicamento> buscarPorId(@PathVariable Long id) {
        return medicamentoService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Crear un medicamento
    @PostMapping
    public ResponseEntity<Medicamento> crear(
            @Valid @RequestBody Medicamento medicamento) {

        Medicamento medicamentoGuardado =
                medicamentoService.guardar(medicamento);

        return ResponseEntity.ok(medicamentoGuardado);
    }

    // Actualizar un medicamento
    @PutMapping("/{id}")
    public ResponseEntity<Medicamento> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody Medicamento medicamento) {

        return medicamentoService.actualizar(id, medicamento)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Eliminar un medicamento
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {

        if (!medicamentoService.eliminar(id)) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.noContent().build();
    }
}
