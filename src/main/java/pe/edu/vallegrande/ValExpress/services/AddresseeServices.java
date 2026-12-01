package pe.edu.vallegrande.ValExpress.services;

import pe.edu.vallegrande.ValExpress.entity.Addressee;
import pe.edu.vallegrande.ValExpress.repository.AddresseeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service 
public class AddresseeServices {
    
    @Autowired 
    private AddresseeRepository addresseeRepository;

    public List<Addressee> listarActivos() {
        return addresseeRepository.findByDeletedAtIsNull();
    }

    public Addressee guardar(Addressee addressee) {
        return addresseeRepository.save(addressee);
    }

    public Addressee actualizar(Integer id, Addressee addressee) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new RuntimeException("Addressee no encontrado"));
        existente.setNames(addressee.getNames());
        existente.setId(addressee.getId());
        existente.setNumber_cellphone(addressee.getNumber_cellphone());
        existente.setNumber_document(addressee.getNumber_document());
        existente.setUbigeo(addressee.getUbigeo());
        return addresseeRepository.save(existente);

    }

    public void eliminar(Integer id) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new RuntimeException("Addressee no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        addresseeRepository.save(existente);
    }

    public List<Addressee> listarEliminados() {
        return addresseeRepository.findByDeletedAtIsNotNull();
    }

    public void restaurar(Integer id) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new RuntimeException("Addressee no encontrado"));
        existente.setDeletedAt(null);
        addresseeRepository.save(existente);
    }




}
