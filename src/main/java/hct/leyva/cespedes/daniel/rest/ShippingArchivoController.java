package hct.leyva.cespedes.daniel.rest;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import hct.leyva.cespedes.daniel.service.ShippingArchivoService;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/shipping-archivo")
@RequiredArgsConstructor
public class ShippingArchivoController {

    private static final MediaType EXCEL = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ShippingArchivoService shippingArchivoService;

    // consumes = multipart: así Swagger muestra el botón "Choose File" en vez de un JSON
    @PostMapping(value = "/importar/excel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importarExcel(@RequestParam MultipartFile archivo) throws IOException {
        return shippingArchivoService.importarExcel(archivo);
    }

    @PostMapping(value = "/importar/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> importarCSV(@RequestParam MultipartFile archivo) throws IOException {
        return shippingArchivoService.importarCSV(archivo);
    }

    @GetMapping("/exportar/excel")
    public ResponseEntity<byte[]> exportarExcel() throws IOException {
        return ResponseEntity.ok().contentType(EXCEL).body(shippingArchivoService.exportarExcel());
    }

    // Para descargar desde Swagger o el navegador: lleva Content-Disposition, así se guarda como envios.xlsx.
    // El botón del frontend sigue usando /exportar/excel (sin esa cabecera).
    @GetMapping("/exportar/excel/descargar")
    public ResponseEntity<byte[]> descargarExcel() throws IOException {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("envios.xlsx").build().toString())
                .contentType(EXCEL)
                .body(shippingArchivoService.exportarExcel());
    }

    // Sin Content-Disposition: Chrome devuelve 204 vacío al pedir un PDF con fetch/XHR
    @GetMapping("/exportar/pdf")
    public ResponseEntity<byte[]> exportarPDF() throws IOException {
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).body(shippingArchivoService.exportarPDF());
    }

    // Para descargar desde Swagger o el navegador: lleva Content-Disposition, así se guarda como envios.pdf.
    // El botón del frontend sigue usando /exportar/pdf (sin esa cabecera).
    @GetMapping("/exportar/pdf/descargar")
    public ResponseEntity<byte[]> descargarPDF() throws IOException {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("envios.pdf").build().toString())
                .contentType(MediaType.APPLICATION_PDF)
                .body(shippingArchivoService.exportarPDF());
    }
}
