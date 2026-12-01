package pe.edu.vallegrande.ValExpress.services;


import pe.edu.vallegrande.ValExpress.entity.Ubigeo;
import pe.edu.vallegrande.ValExpress.repository.UbigeoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Ubigeo;
import pe.edu.vallegrande.ValExpress.repository.UbigeoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Service
public class UbigeoServices {
    @Autowired 
    private UbigeoRepository ubigeoRepository;
    
    public List<Ubigeo> listarTodos() {
        return ubigeoRepository.findAll();
    }

    public Ubigeo guardar(Ubigeo ubigeo) {
        return ubigeoRepository.save(ubigeo);
    }

    public Ubigeo actualizar(Integer id, Ubigeo ubigeo) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new RuntimeException("Ubigeo no encontrado"));
        existente.setCode(ubigeo.getCode());
        existente.setName(ubigeo.getName());
        return ubigeoRepository.save(existente);
    }

    public Ubigeo eliminar(Integer id) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new RuntimeException("Ubigeo no encontrado"));
        ubigeoRepository.delete(existente);
        return existente;
    }

    public List<Ubigeo> listarEliminados() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'listarEliminados'");
    }

    public Ubigeo restaurar(Integer id) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'restaurar'");
    }

}
