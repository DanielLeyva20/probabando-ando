package pe.edu.vallegrande.ValExpress.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.ValExpress.entity.Shipping;
import pe.edu.vallegrande.ValExpress.services.ShippingServices;

import java.util.List;

@RestController
@RequestMapping("/shippings")
public class ShippingController {

    @Autowired
    private ShippingServices shippingServices;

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
