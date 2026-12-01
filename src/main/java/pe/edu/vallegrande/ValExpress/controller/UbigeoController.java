package pe.edu.vallegrande.ValExpress.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.ValExpress.entity.Ubigeo;
import pe.edu.vallegrande.ValExpress.services.UbigeoServices;

import java.util.List;

@RestController
@RequestMapping("/ubigeos")
public class UbigeoController {

    @Autowired
    private UbigeoServices ubigeoServices;

    @GetMapping
    public List<Ubigeo> listarActivos() {
        return ubigeoServices.listarActivos();
    }

    @PostMapping
    public Ubigeo crear(@Valid @RequestBody Ubigeo item) {
        return ubigeoServices.guardar(item);
    }

    @PutMapping("/{id}")
    public Ubigeo actualizar(@PathVariable Integer id, @Valid @RequestBody Ubigeo item) {
        return ubigeoServices.actualizar(id, item);
    }

    @DeleteMapping("/{id}")
    public Ubigeo eliminar(@PathVariable Integer id) {
        return ubigeoServices.eliminar(id);
    }

    @GetMapping("/eliminados")
    public List<Ubigeo> listarEliminados() {
        return ubigeoServices.listarEliminados();
    }

    @PutMapping("/restaurar/{id}")
    public Ubigeo restaurar(@PathVariable Integer id) {
        return ubigeoServices.restaurar(id);
    }
}
