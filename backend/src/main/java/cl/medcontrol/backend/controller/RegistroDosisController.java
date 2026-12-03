package cl.medcontrol.backend.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.medcontrol.backend.model.RegistroDosis;
import cl.medcontrol.backend.service.RegistroDosisService;



import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.validation.annotation.Validated;

import java.security.Principal;

@RestController
@RequestMapping("/api")
@Validated
public class RegistroDosisController {

    private final RegistroDosisService registroDosisService;

    public RegistroDosisController(
            RegistroDosisService registroDosisService) {
        this.registroDosisService = registroDosisService;
    }

    @GetMapping("/dosis/me")
    public List<RegistroDosis> listarHistorial(Principal principal) {
        return registroDosisService.listarHistorial(
            principal.getName()
        );
    }

    @GetMapping("/dosis/me/pendientes")
    public List<RegistroDosis> listarPendientes(Principal principal) {
        return registroDosisService.listarPendientes(
            principal.getName()
        );
    }

    @PostMapping("/horarios/{horarioDosisId}/dosis")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroDosis crearPendiente(
            Principal principal,
            @PathVariable Long horarioDosisId,
            @Valid @RequestBody CrearDosisRequest request) {

        return registroDosisService.crearPendiente(
            principal.getName(),
            horarioDosisId,
            request.getFechaHoraProgramada()
        );
    }

    @PostMapping("/dosis/{id}/tomar")
    public RegistroDosis registrarTomada(
            Principal principal,
            @PathVariable Long id) {

        return registroDosisService.registrarTomada(
            principal.getName(),
            id
        );
    }

    @PostMapping("/dosis/{id}/omitir")
    public RegistroDosis registrarOmitida(
            Principal principal,
            @PathVariable Long id) {

        return registroDosisService.registrarOmitida(
            principal.getName(),
            id
        );
    }

    public static class CrearDosisRequest {

        @NotNull(message = "La fecha y hora programadas son obligatorias")
        private LocalDateTime fechaHoraProgramada;

        public LocalDateTime getFechaHoraProgramada() {
            return fechaHoraProgramada;
        }

        public void setFechaHoraProgramada(
                LocalDateTime fechaHoraProgramada) {
            this.fechaHoraProgramada = fechaHoraProgramada;
        }
    }
}
