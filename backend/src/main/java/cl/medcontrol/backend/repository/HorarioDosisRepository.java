package cl.medcontrol.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.HorarioDosis;

public interface HorarioDosisRepository
        extends JpaRepository<HorarioDosis, Long> {

    List<HorarioDosis> findByTratamientoMedicamentoId(
            Long tratamientoMedicamentoId);

    List<HorarioDosis> findByActivoTrue();

    List<HorarioDosis> findByTratamientoMedicamentoIdAndActivoTrue(
            Long tratamientoMedicamentoId);
}