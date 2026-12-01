package pe.edu.vallegrande.ValExpress.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.ValExpress.entity.Addressee;
import pe.edu.vallegrande.ValExpress.services.AddresseeServices;

import java.util.List;

@RestController
@RequestMapping("/addressees")
public class AddresseeController {

    @Autowired
    private AddresseeServices addresseeServices;

    @GetMapping
    public List<Addressee> listarActivos() {
        return addresseeServices.listarActivos();
    }

    @PostMapping
    public Addressee crear(@Valid @RequestBody Addressee item) {
        return addresseeServices.guardar(item);
    }

    @PutMapping("/{id}")
    public Addressee actualizar(@PathVariable Integer id, @Valid @RequestBody Addressee item) {
        return addresseeServices.actualizar(id, item);
    }

    @DeleteMapping("/{id}")
    public Addressee eliminar(@PathVariable Integer id) {
        return addresseeServices.eliminar(id);
    }

    @GetMapping("/eliminados")
    public List<Addressee> listarEliminados() {
        return addresseeServices.listarEliminados();
    }

    @PutMapping("/restaurar/{id}")
    public Addressee restaurar(@PathVariable Integer id) {
        return addresseeServices.restaurar(id);
    }
}
