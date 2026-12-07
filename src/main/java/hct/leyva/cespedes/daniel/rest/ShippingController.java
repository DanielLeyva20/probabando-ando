package hct.leyva.cespedes.daniel.rest;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import hct.leyva.cespedes.daniel.model.Shipping;
import hct.leyva.cespedes.daniel.service.ShippingServices;

import java.util.List;

@RestController
@RequestMapping("/shippings")
@RequiredArgsConstructor
public class ShippingController {

    private final ShippingServices shippingServices;

    @GetMapping
    public List<Shipping> listarActivos() {
        return shippingServices.listarActivos();
    }

    @PostMapping
    public Shipping crear(@Valid @RequestBody Shipping item) {
        return shippingServices.guardar(item);
    }

    @PutMapping("/{id}")
    public Shipping actualizar(@PathVariable Integer id, @Valid @RequestBody Shipping item) {
        return shippingServices.actualizar(id, item);
    }

    @DeleteMapping("/{id}")
    public Shipping eliminar(@PathVariable Integer id) {
        return shippingServices.eliminar(id);
    }

    @GetMapping("/eliminados")
    public List<Shipping> listarEliminados() {
        return shippingServices.listarEliminados();
    }

    @PutMapping("/restaurar/{id}")
    public Shipping restaurar(@PathVariable Integer id) {
        return shippingServices.restaurar(id);
    }
}
