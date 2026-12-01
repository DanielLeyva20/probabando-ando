package pe.edu.vallegrande.ValExpress.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Shipping;
import pe.edu.vallegrande.ValExpress.repository.ShippingRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ShippingServices {

    @Autowired
    private ShippingRepository shippingRepository;

    public List<Shipping> listarActivos() {
        return shippingRepository.findByDeletedAtIsNull();
    }

    public Shipping guardar(Shipping item) {
        return shippingRepository.save(item);
    }

    public Shipping actualizar(Integer id, Shipping item) {
        Shipping existente = shippingRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Shipping no encontrado"));
        existente.setCode(item.getCode());
        existente.setWeigh(item.getWeigh());
        existente.setStatu(item.getStatu());
        existente.setUbigeo(item.getUbigeo());
        existente.setAddresseeId(item.getAddresseeId());
        return shippingRepository.save(existente);
    }

    public Shipping eliminar(Integer id) {
        Shipping existente = shippingRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Shipping no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return shippingRepository.save(existente);
    }

    public List<Shipping> listarEliminados() {
        return shippingRepository.findByDeletedAtIsNotNull();
    }

    public Shipping restaurar(Integer id) {
        Shipping existente = shippingRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Shipping no encontrado"));
        existente.setDeletedAt(null);
        return shippingRepository.save(existente);
    }
}
