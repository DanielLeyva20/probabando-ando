package pe.edu.vallegrande.ValExpress.controller;

import pe.edu.vallegrande.ValExpress.entity.Charge;
import pe.edu.vallegrande.ValExpress.services.ChargeServices;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController 
@RequestMapping ("/charges")
public class ChargeController {
    @Autowired 
    private ChargeServices chargeServices;

    @GetMapping 
    public List<Charge> listarTodos() {
        return chargeServices.listarTodos();
    }

    @PostMapping 
    public Charge crear(@Valid @RequestBody Charge charge) {
        return chargeServices.guardar(charge);
    }

    @PutMapping ("/{id}")
    public Charge actualizar(@PathVariable Integer id, @Valid @RequestBody Charge charge) {
        return chargeServices.actualizar(id, charge);
    }

    @DeleteMapping ("/{id}")
    public Charge eliminar(@PathVariable Integer id) {
        return chargeServices.eliminar(id);
    }
    
}
