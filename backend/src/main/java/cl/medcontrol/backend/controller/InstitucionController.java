package cl.medcontrol.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import cl.medcontrol.backend.dto.InstitucionRequest;
import cl.medcontrol.backend.model.Institucion;
import cl.medcontrol.backend.service.InstitucionService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/instituciones")
public class InstitucionController {

    private final InstitucionService institucionService;

    public InstitucionController(
            InstitucionService institucionService) {
        this.institucionService = institucionService;
    }

    @GetMapping
    public ResponseEntity<List<Institucion>> listarTodas() {
        return ResponseEntity.ok(
                institucionService.listarTodas()
        );
    }

    @GetMapping("/activas")
    public ResponseEntity<List<Institucion>> listarActivas() {
        return ResponseEntity.ok(
                institucionService.listarActivas()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Institucion> buscarPorId(
            @PathVariable Long id) {

        return institucionService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Institucion> crear(
            @Valid @RequestBody InstitucionRequest datos) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(institucionService.crear(datos));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Institucion> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody InstitucionRequest datos) {

        return institucionService.actualizar(id, datos)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<Institucion> cambiarEstado(
            @PathVariable Long id,
            @RequestBody EstadoInstitucionRequest solicitud) {

        return institucionService.cambiarEstado(
                id,
                solicitud.isActivo()
        )
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());
    }

    public static class EstadoInstitucionRequest {

        private boolean activo;

        public EstadoInstitucionRequest() {
        }

        public boolean isActivo() {
            return activo;
        }

        public void setActivo(boolean activo) {
            this.activo = activo;
        }
    }
}
