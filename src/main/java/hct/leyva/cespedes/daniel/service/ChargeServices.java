package hct.leyva.cespedes.daniel.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import hct.leyva.cespedes.daniel.model.Charge;
import hct.leyva.cespedes.daniel.repository.ChargeRepository;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class ChargeServices {

    private final ChargeRepository chargeRepository;

    public List<Charge> listarTodos() {
        return chargeRepository.findAll();
    }

    public Charge guardar(Charge charge) {
        return chargeRepository.save(charge);
    }

    public Charge actualizar(Integer id, Charge charge) {
        Charge existente = chargeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Charge no encontrado"));
        existente.setNames(charge.getNames());
        existente.setLastnames(charge.getLastnames());
        existente.setShipping(charge.getShipping());
        return chargeRepository.save(existente);
    }

    public Charge eliminar(Integer id) {
        Charge existente = chargeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Charge no encontrado"));
        chargeRepository.delete(existente);
        return existente;
    }
}
