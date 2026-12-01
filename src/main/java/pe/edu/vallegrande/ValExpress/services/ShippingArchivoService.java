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
class ItextClasspathCheck {}
public class ShippingArchivoService {
    private static final String [] COLUMNAS = {"id", "code", "statu", "deletedAt"};

    @Autowired 
    private ShippingRepository shippingRepository;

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
                String code = dataFormatter.formatCellValue(fila.getCell(1)).trim();
                String statu = dataFormatter.formatCellValue(fila.getCell(2)).trim();
                if (procesarFila(code, statu, errores)) {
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
                if (valores.length < 3) {
                    errores.add("Línea " + numeroFila + ": número insuficiente de columnas");
                    continue;
                }
                if (procesarFila(valores[1].trim(), valores[2].trim(), errores)) {
                    importados++;
                }
            }
        }
        return Map.of("importados", importados, "errores", errores);
    }

    private boolean procesarFila(String code, String statu, List<String> errores) {
        if (code == null || code.isBlank()) {
            errores.add("Código inválido: " + code);
            return false;
        }
        if (statu == null || statu.isBlank()) {
            errores.add("Estado inválido: " + statu);
            return false;
        }
        Shipping shipping = new Shipping();
        shipping.setCode(code);
        shipping.setStatu(statu);
        shippingRepository.save(shipping);
        return true;
    }

    public byte[] exportarExcel() throws IOException {
        List<Shipping> shippings = shippingRepository.findAll();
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
                fila.createCell(2).setCellValue(shipping.getStatu());
                fila.createCell(3).setCellValue(shipping.getDeletedAt() != null ? shipping.getDeletedAt().toString() : "");
            }
            
            for (int i = 0; i < COLUMNAS.length; i++) {
                hoja.autoSizeColumn(i);
            }
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }

    public byte[] exportarPDF() throws IOException {
        List<Shipping> shippings = shippingRepository.findAll();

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
                tabla.addCell(shipping.getStatu());
                tabla.addCell(shipping.getDeletedAt() != null ? shipping.getDeletedAt().toString() : "");
            }
            documento.add(tabla);

            documento.close();
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            return salida.toByteArray();
        }catch (DocumentException e) {
            throw new IOException("Error al generar el PDF", e);
        }
    }
}


