package pe.edu.vallegrande.ValExpress.controller;

import pe.edu.vallegrande.ValExpress.entity.Shipping;
import pe.edu.vallegrande.ValExpress.services.ShippingServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController 
@RequestMapping ("/shippings")
public class ShippingController {
    @Autowired 
    private ShippingServices shippingServices;

    @GetMapping
    public List<Shipping> listarActivos() {
        return shippingServices.listarActivos();
    }

    @PostMapping 
    public Shipping crear(@RequestBody Shipping shipping) {
        return shippingServices.guardar(shipping);
    }
    
    @PutMapping ("/{id}")
    public Shipping actualizar(@PathVariable Integer id, @RequestBody Shipping shipping) {
        return shippingServices.actualizar(id, shipping);
    }

    @DeleteMapping ("/{id}")
    public void eliminarLogico(@PathVariable Integer id) {
        shippingServices.eliminarLogico(id);
    }

    @GetMapping("/eliminados")
    public List<Shipping> listarEliminados() {
        return shippingServices.listarEliminados();
    }

    @PutMapping ("/restaurar/{id}")
    public void restaurar(@PathVariable Integer id) {
        shippingServices.restaurar(id);
    }
    
}
