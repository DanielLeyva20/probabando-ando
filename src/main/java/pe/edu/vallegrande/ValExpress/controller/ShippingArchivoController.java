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
import pe.edu.vallegrande.ValExpress.services.ShippingArchivoService;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/shipping-archivo")
public class ShippingArchivoController {

    private static final MediaType EXCEL = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    @Autowired
    private ShippingArchivoService shippingArchivoService;

    @PostMapping("/importar/excel")
    public Map<String, Object> importarExcel(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return shippingArchivoService.importarExcel(archivo);
    }

    @PostMapping("/importar/csv")
    public Map<String, Object> importarCSV(@RequestParam("archivo") MultipartFile archivo) throws IOException {
        return shippingArchivoService.importarCSV(archivo);
    }

    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ResponseEntity.ok().contentType(EXCEL).body(shippingArchivoService.exportarExcel());
    }

    // Sin Content-Disposition: Chrome devuelve 204 vacío al pedir un PDF con fetch/XHR
    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPDF() throws IOException {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(shippingArchivoService.exportarPDF());
    }
}
