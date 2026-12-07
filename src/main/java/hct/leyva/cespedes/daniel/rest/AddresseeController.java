package hct.leyva.cespedes.daniel.rest;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import hct.leyva.cespedes.daniel.model.Addressee;
import hct.leyva.cespedes.daniel.service.AddresseeServices;

import java.util.List;

@RestController
@RequestMapping("/addressees")
@RequiredArgsConstructor
public class AddresseeController {

    private final AddresseeServices addresseeServices;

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
