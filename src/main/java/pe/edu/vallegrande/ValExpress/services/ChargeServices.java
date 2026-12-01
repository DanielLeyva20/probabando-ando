package pe.edu.vallegrande.ValExpress.services;


import pe.edu.vallegrande.ValExpress.entity.Charge;
import pe.edu.vallegrande.ValExpress.repository.ChargeRepository;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Charge;
import pe.edu.vallegrande.ValExpress.repository.ChargeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@Service 
public class ChargeServices {
    @Autowired 
    private ChargeRepository chargeRepository;

    public List<Charge> listarTodos() {
        return chargeRepository.findAll();
    }

    public Charge guardar(Charge charge) {
        return chargeRepository.save(charge);
    }

    public Charge actualizar(Integer id, Charge charge) {
        Charge existente = chargeRepository.findById(id).orElseThrow(() -> new RuntimeException("Charge no encontrado"));
        existente.setNames(charge.getNames());
        existente.setLastnames(charge.getLastnames());
        return chargeRepository.save(existente);
    }

    public Charge eliminar(Integer id) {
        Charge existente = chargeRepository.findById(id).orElseThrow(() -> new RuntimeException("Charge no encontrado"));
        chargeRepository.delete(existente);
        return existente;
    }
}
