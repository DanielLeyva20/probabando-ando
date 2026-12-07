package hct.leyva.cespedes.daniel.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import hct.leyva.cespedes.daniel.model.Addressee;

public interface AddresseeRepository extends JpaRepository<Addressee, Integer> {

    // WHERE deleted_at IS NULL: solo los activos
    List<Addressee> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL: los eliminados lógicamente
    List<Addressee> findByDeletedAtIsNotNull();
}
