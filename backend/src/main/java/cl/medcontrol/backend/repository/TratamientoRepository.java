package cl.medcontrol.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.Tratamiento;

public interface TratamientoRepository
        extends JpaRepository<Tratamiento, Long> {

    List<Tratamiento> findByPacienteId(Long pacienteId);

    List<Tratamiento> findByEstado(String estado);

    List<Tratamiento> findByPacienteIdAndEstado(
            Long pacienteId,
            String estado);
}