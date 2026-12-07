package hct.leyva.cespedes.daniel.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import hct.leyva.cespedes.daniel.model.Charge;

public interface ChargeRepository extends JpaRepository<Charge, Integer> {
}
