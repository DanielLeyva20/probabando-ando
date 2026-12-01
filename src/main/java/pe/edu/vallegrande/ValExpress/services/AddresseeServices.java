package pe.edu.vallegrande.ValExpress.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Addressee;
import pe.edu.vallegrande.ValExpress.repository.AddresseeRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class AddresseeServices {

    @Autowired
    private AddresseeRepository addresseeRepository;

    public List<Addressee> listarActivos() {
        return addresseeRepository.findByDeletedAtIsNull();
    }

    public Addressee guardar(Addressee item) {
        return addresseeRepository.save(item);
    }

    public Addressee actualizar(Integer id, Addressee item) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Addressee no encontrado"));
        existente.setNames(item.getNames());
        existente.setLastnames(item.getLastnames());
        existente.setNumber_cellphone(item.getNumber_cellphone());
        existente.setType_document(item.getType_document());
        existente.setNumber_document(item.getNumber_document());
        existente.setUbigeo(item.getUbigeo());
        return addresseeRepository.save(existente);
    }

    public Addressee eliminar(Integer id) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Addressee no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return addresseeRepository.save(existente);
    }

    public List<Addressee> listarEliminados() {
        return addresseeRepository.findByDeletedAtIsNotNull();
    }

    public Addressee restaurar(Integer id) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Addressee no encontrado"));
        existente.setDeletedAt(null);
        return addresseeRepository.save(existente);
    }
}
