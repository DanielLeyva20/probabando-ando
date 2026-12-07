package hct.leyva.cespedes.daniel.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import hct.leyva.cespedes.daniel.model.Ubigeo;
import hct.leyva.cespedes.daniel.repository.UbigeoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class UbigeoServices {

    private final UbigeoRepository ubigeoRepository;

    public List<Ubigeo> listarActivos() {
        return ubigeoRepository.findByDeletedAtIsNull();
    }

    public Ubigeo guardar(Ubigeo item) {
        return ubigeoRepository.save(item);
    }

    public Ubigeo actualizar(Integer id, Ubigeo item) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Ubigeo no encontrado"));
        existente.setDepartment(item.getDepartment());
        existente.setProvince(item.getProvince());
        existente.setDistrict(item.getDistrict());
        existente.setDirection(item.getDirection());
        return ubigeoRepository.save(existente);
    }

    public Ubigeo eliminar(Integer id) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Ubigeo no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return ubigeoRepository.save(existente);
    }

    public List<Ubigeo> listarEliminados() {
        return ubigeoRepository.findByDeletedAtIsNotNull();
    }

    public Ubigeo restaurar(Integer id) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Ubigeo no encontrado"));
        existente.setDeletedAt(null);
        return ubigeoRepository.save(existente);
    }
}
