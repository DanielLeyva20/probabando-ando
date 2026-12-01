package pe.edu.vallegrande.ValExpress.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Ubigeo;

public interface UbigeoRepository extends JpaRepository<Ubigeo, Integer> {

    // WHERE deleted_at IS NULL: solo los activos
    List<Ubigeo> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL: los eliminados lógicamente
    List<Ubigeo> findByDeletedAtIsNotNull();
}
