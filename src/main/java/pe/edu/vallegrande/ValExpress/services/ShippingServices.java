package pe.edu.vallegrande.ValExpress.services;

import pe.edu.vallegrande.ValExpress.entity.Shipping;
import pe.edu.vallegrande.ValExpress.repository.ShippingRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.List;

@Service 
public class ShippingServices {
    
    @Autowired 
    private ShippingRepository repository;

    public List<Shipping> listarActivos() {
        return repository.findByDeletedAtIsNull("activo");
    }

    public Shipping guardar(Shipping shipping) {
        return repository.save(shipping);
    }

    public Shipping actualizar(Integer id, Shipping shipping) {
        Shipping existente = repository.findById(id).orElseThrow(() -> new RuntimeException("Shipping no encontrado"));
        existente.setCode(shipping.getCode());
        existente.setStatu(shipping.getStatu());
        return repository.save(existente);
    }

    public Shipping eliminarLogico(Integer id) {
        Shipping existente = repository.findById(id).orElseThrow(() -> new RuntimeException("Shipping no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return repository.save(existente);
    }

    public List<Shipping> listarEliminados() {
        return repository.findByDeletedAtIsNotNull();
    }

    public Shipping restaurar(Integer id) {
        Shipping existente = repository.findById(id).orElseThrow(() -> new RuntimeException("Shipping no encontrado"));
        existente.setDeletedAt(null);
        return repository.save(existente);
    }
}
