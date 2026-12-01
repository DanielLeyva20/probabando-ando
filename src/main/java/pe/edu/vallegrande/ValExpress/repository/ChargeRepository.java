package pe.edu.vallegrande.ValExpress.repository;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Charge;

@SpringBootApplication
public interface ChargeRepository extends JpaRepository<Charge, Integer> {


}
