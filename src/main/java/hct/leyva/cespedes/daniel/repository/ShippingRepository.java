package hct.leyva.cespedes.daniel.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import hct.leyva.cespedes.daniel.model.Shipping;

public interface ShippingRepository extends JpaRepository<Shipping, Integer> {

    List<Shipping> findByCodeContaining(String code);

    List<Shipping> findByStatuContaining(String statu);

    // WHERE deleted_at IS NULL: solo los activos
    List<Shipping> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL: los eliminados lógicamente
    List<Shipping> findByDeletedAtIsNotNull();
}
