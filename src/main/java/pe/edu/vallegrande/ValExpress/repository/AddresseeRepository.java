package pe.edu.vallegrande.ValExpress.repository;

import java.util.List;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Addressee;

@SpringBootApplication
public interface AddresseeRepository extends JpaRepository<Addressee, Integer> {

    // WHERE deleted_at IS NULL  -> solo los activos (para la eliminación lógica)
    List<Addressee> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL  -> los eliminados lógicamente (para elegir cuál restaurar)
    List<Addressee> findByDeletedAtIsNotNull();

    // true si ya existe alguien con ese dni / correo (lo usa la importación para no duplicar)
    boolean existsByDni(String dni);

    boolean existsByCorreo(String correo);
}

