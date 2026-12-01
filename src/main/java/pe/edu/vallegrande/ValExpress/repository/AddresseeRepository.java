package pe.edu.vallegrande.ValExpress.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Addressee;

public interface AddresseeRepository extends JpaRepository<Addressee, Integer> {

    // WHERE deleted_at IS NULL: solo los activos
    List<Addressee> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL: los eliminados lógicamente
    List<Addressee> findByDeletedAtIsNotNull();
}
