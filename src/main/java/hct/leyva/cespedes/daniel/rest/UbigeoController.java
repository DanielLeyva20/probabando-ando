package hct.leyva.cespedes.daniel.rest;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import hct.leyva.cespedes.daniel.model.Ubigeo;
import hct.leyva.cespedes.daniel.service.UbigeoServices;

import java.util.List;

@RestController
@RequestMapping("/ubigeos")
@RequiredArgsConstructor
public class UbigeoController {

    private final UbigeoServices ubigeoServices;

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
