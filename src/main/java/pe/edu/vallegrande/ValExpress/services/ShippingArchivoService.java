package pe.edu.vallegrande.ValExpress.services;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import pe.edu.vallegrande.ValExpress.entity.Shipping;
import pe.edu.vallegrande.ValExpress.repository.UbigeoRepository;
import pe.edu.vallegrande.ValExpress.repository.ShippingRepository;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ShippingArchivoService {

    private static final String[] COLUMNAS = {"id", "code", "weigh", "statu", "ubigeo_id", "addressee_id"};

    @Autowired 
    private ShippingRepository shippingRepository;

    @Autowired
    private UbigeoRepository ubigeoRepository;

    public Map<String, Object> importarExcel(MultipartFile archivo) throws IOException {
        List<String> errores = new ArrayList<>();
        int importados = 0;
        DataFormatter dataFormatter = new DataFormatter();
        try (Workbook workbook = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet hoja = workbook.getSheetAt(0);
            for (int i = 1; i <= hoja.getLastRowNum(); i++) {
                Row fila = hoja.getRow(i);
                if (fila == null) {
                    continue;
                }
                String[] valores = new String[COLUMNAS.length];
                for (int c = 0; c < COLUMNAS.length; c++) {
                    valores[c] = dataFormatter.formatCellValue(fila.getCell(c)).trim();
                }
                if (procesarFila(valores, errores)) {
                    importados++;
                }
            }
        }
        return Map.of("importados", importados, "errores", errores);
    }

    public Map<String, Object> importarCSV(MultipartFile archivo) throws IOException {
        List<String> errores = new ArrayList<>();
        int importados = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String linea;
            int numeroFila = 0;
            while ((linea = br.readLine()) != null) {
                numeroFila++;
                if (numeroFila == 1) {
                    continue;
                }
                String[] valores = linea.split("[,;]", -1);
                if (valores.length < COLUMNAS.length) {
                    errores.add("Línea " + numeroFila + ": número insuficiente de columnas");
                    continue;
                }
                if (procesarFila(valores, errores)) {
                    importados++;
                }
            }
        }
        return Map.of("importados", importados, "errores", errores);
    }

    // valores: id, code, weigh, statu, ubigeo_id, addressee_id
    private boolean procesarFila(String[] valores, List<String> errores) {
        String code = valores[1].trim();
        String statu = valores[3].trim();
        if (code.isBlank()) {
            errores.add("Código inválido: " + code);
            return false;
        }
        if (statu.isBlank()) {
            errores.add("Estado inválido en " + code);
            return false;
        }
        try {
            Shipping shipping = new Shipping();
            shipping.setCode(code);
            shipping.setWeigh(Integer.parseInt(valores[2].trim()));
            shipping.setStatu(statu);
            shipping.setUbigeo(ubigeoRepository.getReferenceById(Integer.parseInt(valores[4].trim())));
            shipping.setAddresseeId(Integer.parseInt(valores[5].trim()));
            shippingRepository.save(shipping);
            return true;
        } catch (RuntimeException e) {
            errores.add("No se pudo guardar " + code + ": " + e.getMessage());
            return false;
        }
    }

    public byte[] exportarExcel() throws IOException {
        List<Shipping> shippings = shippingRepository.findByDeletedAtIsNull();
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Sheet hoja = workbook.createSheet("Shippings");

            Row cabecera = hoja.createRow(0);
            for (int i = 0; i < COLUMNAS.length; i++) {
                cabecera.createCell(i).setCellValue(COLUMNAS[i]);
            }
            int numeroFila = 1;
            for (Shipping shipping : shippings) {
                Row fila = hoja.createRow(numeroFila++);
                fila.createCell(0).setCellValue(shipping.getId());
                fila.createCell(1).setCellValue(shipping.getCode());
                fila.createCell(2).setCellValue(shipping.getWeigh());
                fila.createCell(3).setCellValue(shipping.getStatu());
                fila.createCell(4).setCellValue(shipping.getUbigeo().getId());
                fila.createCell(5).setCellValue(shipping.getAddresseeId());
            }
            
            for (int i = 0; i < COLUMNAS.length; i++) {
                hoja.autoSizeColumn(i);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    public byte[] exportarPDF() throws IOException {
        List<Shipping> shippings = shippingRepository.findByDeletedAtIsNull();

        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document documento = new Document();
            PdfWriter.getInstance(documento, outputStream);
            documento.open();

            documento.add(new Paragraph("Lista de Shippings"));
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(COLUMNAS.length);
            tabla.setWidthPercentage(100);

            for (String columna : COLUMNAS) {
                tabla.addCell(columna);
            }
            for (Shipping shipping : shippings) {
                tabla.addCell(String.valueOf(shipping.getId()));
                tabla.addCell(shipping.getCode());
                tabla.addCell(String.valueOf(shipping.getWeigh()));
                tabla.addCell(shipping.getStatu());
                tabla.addCell(String.valueOf(shipping.getUbigeo().getId()));
                tabla.addCell(String.valueOf(shipping.getAddresseeId()));
            }
            documento.add(tabla);

            documento.close();
            return outputStream.toByteArray();
        } catch (DocumentException e) {
            throw new IOException("Error al generar el PDF", e);
        }
    }
}
