package pe.edu.vallegrande.ValExpress.controller;

import pe.edu.vallegrande.ValExpress.entity.Addressee;
import pe.edu.vallegrande.ValExpress.services.AddresseeServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/addressees")
public class AddresseeController {
    @Autowired 
    private AddresseeServices service;

    @GetMapping
    public List<Addressee> listarActivos() {
        return service.listarActivos();
    }

    @PostMapping 
    public Addressee crear(@RequestBody Addressee addressee) {
        return service.guardar(addressee);
    }
    
    @PutMapping ("/{id}")
    public Addressee actualizar(@PathVariable Integer id, @RequestBody Addressee addressee) {
        return service.actualizar(id, addressee);
    }

    @DeleteMapping ("/{id}")
    public void eliminar(@PathVariable Integer id) {
        service.eliminar(id);
    }

    @GetMapping("/eliminados")
    public List<Addressee> listarEliminados() {
        return service.listarEliminados();
    }

    @PutMapping ("/restaurar/{id}")
    public void restaurar(@PathVariable Integer id) {
        service.restaurar(id);
    }
}

