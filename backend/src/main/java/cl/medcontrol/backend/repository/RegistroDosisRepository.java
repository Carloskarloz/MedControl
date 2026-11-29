package cl.medcontrol.backend.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.RegistroDosis;

public interface RegistroDosisRepository
        extends JpaRepository<RegistroDosis, Long> {

    List<RegistroDosis> findByHorarioDosisId(Long horarioDosisId);

    List<RegistroDosis> findByEstado(String estado);

    List<RegistroDosis> findByFechaHoraProgramadaBetween(
            LocalDateTime inicio,
            LocalDateTime fin);

    List<RegistroDosis> findByEstadoAndFechaHoraProgramadaBefore(
            String estado,
            LocalDateTime fechaHora);

    boolean existsByHorarioDosisIdAndFechaHoraProgramada(
            Long horarioDosisId,
            LocalDateTime fechaHoraProgramada);

    List<RegistroDosis>
        findByHorarioDosis_TratamientoMedicamento_Tratamiento_Paciente_IdOrderByFechaHoraProgramadaDesc(
            Long pacienteId);

    List<RegistroDosis>
        findByHorarioDosis_TratamientoMedicamento_Tratamiento_Paciente_IdAndEstadoOrderByFechaHoraProgramadaAsc(
            Long pacienteId,
            String estado);
}
