package pe.edu.vallegrande.ValExpress.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pe.edu.vallegrande.ValExpress.service.ShippingArchivoService;

import java.io.IOException;
import java.util.Map;


@RestController 
@RequestMapping("/api/shipping-archivo")
public class ShippingArchivoController {
    @SuppressWarnings("unused")
    @Autowired 
    private ShippingArchivoService shippingArchivoService;

}
