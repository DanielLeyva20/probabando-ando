package pe.edu.vallegrande.ValExpress.repository;

import java.util.List;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Shipping;

@SpringBootApplication 
public interface ShippingRepository extends JpaRepository<Shipping, Integer> {
    List<Shipping> findByCodeContaining();

    List<Shipping> findByStatuContaining();

    List<Shipping> findByDeletedAtIsNull(String string);

    List<Shipping> findByDeletedAtIsNotNull();


    
}
