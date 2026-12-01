package pe.edu.vallegrande.ValExpress.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Charge;

public interface ChargeRepository extends JpaRepository<Charge, Integer> {
}
