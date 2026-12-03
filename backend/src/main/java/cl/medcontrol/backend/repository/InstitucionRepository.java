
package cl.medcontrol.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.medcontrol.backend.model.Institucion;

public interface InstitucionRepository
        extends JpaRepository<Institucion, Long> {

    List<Institucion> findByActivoTrue();

    List<Institucion> findByTipoIgnoreCase(String tipo);

    boolean existsByRut(String rut);
}
