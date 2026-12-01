package pe.edu.vallegrande.ValExpress.controller;


import pe.edu.vallegrande.ValExpress.entity.Ubigeo;
import pe.edu.vallegrande.ValExpress.services.UbigeoServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController 
@RequestMapping ("/ubigeos")

public class UbigeoController {
    @Autowired 
    private UbigeoServices ubigeoServices;
    
    @GetMapping 
    public List<Ubigeo> listarTodos() {
        return ubigeoServices.listarTodos();
    }

    @PostMapping 
    public Ubigeo crear(@RequestBody Ubigeo ubigeo) {
        return ubigeoServices.guardar(ubigeo);
    }

    @PutMapping ("/{id}")
    public Ubigeo actualizar(@PathVariable Integer id, @RequestBody Ubigeo ubigeo) {
        return ubigeoServices.actualizar(id, ubigeo);
    }

    @DeleteMapping ("/{id}")
    public Ubigeo eliminar(@PathVariable Integer id) {
        return ubigeoServices.eliminar(id);
    }

////CUIDADO QUE CAMBIO EL SERVICES Y CREO LA FUNCION DE LISTAR ELIMINADOS
    @GetMapping ("/eliminados")
    public List<Ubigeo> listarEliminados() {
        return ubigeoServices.listarEliminados();
    }
//TAMBIEN CREO ACA RESTAURES EN EL SERVICE
    @GetMapping ("/restaurar/{id}")
    public Ubigeo restaurar(@PathVariable Integer id) {
        return ubigeoServices.restaurar(id);
    }
}
