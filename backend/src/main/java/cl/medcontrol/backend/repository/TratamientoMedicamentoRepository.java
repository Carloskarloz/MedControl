package cl.medcontrol.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.TratamientoMedicamento;

public interface TratamientoMedicamentoRepository
        extends JpaRepository<TratamientoMedicamento, Long> {

    List<TratamientoMedicamento> findByTratamientoId(Long tratamientoId);

    List<TratamientoMedicamento> findByMedicamentoId(Long medicamentoId);

    boolean existsByTratamientoIdAndMedicamentoId(
            Long tratamientoId,
            Long medicamentoId);
}