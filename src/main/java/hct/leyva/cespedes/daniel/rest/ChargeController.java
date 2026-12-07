package hct.leyva.cespedes.daniel.rest;

import lombok.RequiredArgsConstructor;
import hct.leyva.cespedes.daniel.model.Charge;
import hct.leyva.cespedes.daniel.service.ChargeServices;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController 
@RequestMapping ("/charges")
@RequiredArgsConstructor
public class ChargeController {
    private final ChargeServices chargeServices;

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
