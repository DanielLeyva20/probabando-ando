package hct.leyva.cespedes.daniel.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import hct.leyva.cespedes.daniel.model.Ubigeo;

public interface UbigeoRepository extends JpaRepository<Ubigeo, Integer> {

    // WHERE deleted_at IS NULL: solo los activos
    List<Ubigeo> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL: los eliminados lógicamente
    List<Ubigeo> findByDeletedAtIsNotNull();
}
