# corregirBE.md — Correcciones del backend ValExpress

Pega cada archivo en la misma ruta de `src/main/java/pe/edu/vallegrande/ValExpress/` (reemplaza todo el contenido). El `pom.xml` estaba bien: no se toca. Primero ejecuta el script `database/init/01_ValExpress.sql` (sección 1): la BD cambió y el código depende de eso.

Probado contra SQL Server 2022 con ese script: arranca y funcionan GET/POST/PUT/DELETE lógico, `/eliminados` y `/restaurar` de Ubigeo, Shipping y Addressee; GET/POST/PUT/DELETE de Charge; exportar Excel/PDF e importar CSV.

## 1. Script SQL (`database/init/01_ValExpress.sql`)

Es tu script original con estos cambios mínimos:

- `Ubigeo.departament` → `department` (typo).
- `Charge.ind` → `id` (la PK se llama igual que en las demás tablas).
- Columna nueva `deleted_at Datetime2 null` en `Ubigeo`, `Shipping` y `Addressee`, para la eliminación lógica.
- Comas que faltaban antes de los `Constraint`, y los nombres con typo (`FK_Addressee_Ubideo`, `UQ_Addresseee...`).
- Quitado el `unique` repetido de `number_document` (ya lo cubre el `Constraint`).
- `GO` después del `Create database`.

```sql
Create database ValExpress;
GO
Use ValExpress;
GO

Create table Ubigeo (
	id int Identity(1,1) Primary Key,
	department nvarchar(20) not null,
	district nvarchar(20) not null,
	province nvarchar(20) not null,
	direction nvarchar(20) not null,
	deleted_at Datetime2 null
	);

Create table Shipping (
	id int Identity(1,1) Primary Key,
	code nvarchar(50) not null unique,
	weigh int not null,
	ubigeo_id int not null,
	statu nvarchar(20) not null,
	created_at Datetime2 null,
	Addressee_id int not null,
	deleted_at Datetime2 null,

	Constraint FK_Shipping_ubigeo Foreign Key (ubigeo_id) References Ubigeo (id)
	);

Create table Addressee (
	id int Identity(1,1) Primary Key,
	names nvarchar(100) not null,
	lastnames nvarchar(100) not null,
	number_cellphone char(9) not null,
	type_document char(3) not null,
	number_document char(12) not null,
	Shipping_id int not null,
	Ubigeo_id int not null,
	deleted_at Datetime2 null,

	Constraint FK_Addressee_Shipping Foreign Key (Shipping_id) References Shipping (id),
	Constraint FK_Addressee_Ubigeo Foreign Key (Ubigeo_id) References Ubigeo (id),
	Constraint UQ_Addressee_number_document Unique (number_document)
	);

Create table Charge (
	id int Identity(1,1) Primary Key,
	names nvarchar(30) not null,
	lastnames nvarchar(50) not null,
	Shipping_id int not null,

	Constraint FK_Charge_Shipping Foreign Key (Shipping_id) References Shipping (id)
	);
GO
```

## 2. Qué fallaba en el código

| # | Problema | Efecto |
|---|----------|--------|
| 1 | No existía la clase con `@SpringBootApplication` + `main` | `spring-boot:run` no arrancaba |
| 2 | `ShippingArchivoController` importaba `...ValExpress.service` (el paquete es `services`) y estaba vacío | error de compilación / 404 |
| 3 | `ShippingArchivoService` sin `@Service` (estaba en una clase `ItextClasspathCheck`) | `NoSuchBeanDefinition` |
| 4 | `exportarPDF` devolvía un `ByteArrayOutputStream` nuevo y vacío | PDF vacío |
| 5 | `@SpringBootApplication` en 3 repositorios | configuración duplicada |
| 6 | `existsByDni` / `existsByCorreo` (esos campos no existen) | `No property 'dni' found` |
| 7 | `findBy...Containing()` sin parámetro y `findByDeletedAtIsNull(String)` | `Method expects at least 1 arguments` |
| 8 | `Ubigeo.getCode/getName` y `Charge.getPrice` lanzaban `UnsupportedOperationException`; `Ubigeo` `eliminados/restaurar` sin implementar | `GET /ubigeos` → 500 |
| 9 | `Shipping.addressee` como relación JPA, pero `Shipping.Addressee_id` no tiene FK y se cruza con `Addressee.Shipping_id` | 500 en GET/PUT y JSON circular |
| 10 | `AddresseeServices.actualizar` hacía `setId` y no actualizaba apellidos ni tipo de documento | pisaba el id |
| 11 | Sin validaciones; un id inexistente o un dato duplicado daba 500; `created_at` siempre `null` | respuestas 500 poco claras |
| 12 | Imports duplicados y `tools.jackson...Spacing` en las entidades; `length` en un `int` | ruido |

## 3. Borrar

```
src/main/java/pe/edu/vallegrande/ValExpress/controller/ShippingArchivoService.java
```

## 4. Cambios de comportamiento

- **`Shipping` usa `addresseeId`** (entero) en lugar de un objeto `addressee`. JSON de ejemplo: `{"code":"E-1","weigh":5,"statu":"ENVIADO","ubigeo":{"id":1},"addresseeId":1}`.
- **Orden de creación** (por el ciclo de la BD): `Ubigeo` → `Shipping` (con un `addresseeId` cualquiera) → `Addressee` (con `shipping.id`) → `Charge`.
- **Eliminación lógica** en `Ubigeo`, `Shipping` y `Addressee`: `DELETE /{id}`, `GET /eliminados`, `PUT /restaurar/{id}`. (En `Ubigeo`, `restaurar` pasó de GET a PUT, como en los otros.) `Charge` borra de verdad.
- **Validaciones**: `@NotBlank`/`@NotNull` en las entidades y `@Valid` en POST y PUT. Un dato faltante devuelve 400 con el campo y el mensaje.
- **Errores** (`config/ErrorHandler.java`): id inexistente → 404; código o documento duplicado, texto demasiado largo o ubigeo inexistente → 409.
- **`created_at`** se rellena solo al crear un Shipping.
- **Importar/exportar Shipping** usa estas columnas, en este orden: `id, code, weigh, statu, ubigeo_id, addressee_id` (la primera fila es la cabecera; el `id` se ignora al importar). Las filas con error aparecen en `errores` y las demás se importan. Exporta solo los activos.

## 5. Archivos corregidos

### `ValExpressApplication.java`

```java
package pe.edu.vallegrande.ValExpress;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ValExpressApplication {

    public static void main(String[] args) {
        SpringApplication.run(ValExpressApplication.class, args);
    }
}
```

### `config/CorsConfig.java`

```java
package pe.edu.vallegrande.ValExpress.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {

    @Bean
    public WebMvcConfigurer corsConfigurer(@Value("${CORS_ORIGINS:http://localhost:4200,http://localhost:5500,http://127.0.0.1:5500}") String[] origenes) {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins(origenes)
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS");
            }
        };
    }
}
```

### `config/ErrorHandler.java`

```java
package pe.edu.vallegrande.ValExpress.config;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ErrorHandler {

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> noEncontrado(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> datosInvalidos(MethodArgumentNotValidException e) {
        Map<String, String> errores = e.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(f -> f.getField(), f -> String.valueOf(f.getDefaultMessage()), (a, b) -> a));
        return ResponseEntity.badRequest().body(errores);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> conflicto(DataIntegrityViolationException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "Dato duplicado, demasiado largo o referencia inexistente"));
    }
}
```

### `entity/Ubigeo.java`

```java
package pe.edu.vallegrande.ValExpress.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "ubigeo")
public class Ubigeo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 20)
    @NotBlank
    private String department;

    @Column(nullable = false, length = 20)
    @NotBlank
    private String district;

    @Column(nullable = false, length = 20)
    @NotBlank
    private String province;

    @Column(nullable = false, length = 20)
    @NotBlank
    private String direction;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
```

### `entity/Shipping.java`

```java
package pe.edu.vallegrande.ValExpress.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Entity 
@Data 
@Table(name = "shipping")

public class Shipping {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 50)
    @NotBlank
    private String code;

    @Column(nullable = false)
    private int weigh;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Ubigeo_id")
    @NotNull
    private Ubigeo ubigeo;

    @Column(nullable = false, length = 20)
    @NotBlank
    private String statu;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "Addressee_id", nullable = false)
    @NotNull
    private Integer addresseeId;

    @PrePersist
    void asignarFechaCreacion() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
```

### `entity/Addressee.java`

```java
package pe.edu.vallegrande.ValExpress.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "addressee")
public class Addressee {
   @Id                                                   
    @GeneratedValue(strategy = GenerationType.IDENTITY)   
    private Integer id;

    @Column(nullable = false, length = 100)     
    @NotBlank
    private String names;

    @Column(nullable = false, length = 100)   
    @NotBlank
    private String lastnames;

    @Column(nullable = false, length = 9)                  
    @NotBlank
    private String number_cellphone;

    @Column(nullable = false, length = 3)
    @NotBlank
    private String type_document;

    @Column (nullable = false, length = 12)
    @NotBlank
    private String number_document;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Shipping_id")
    @NotNull
    private Shipping shipping;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Ubigeo_id")
    @NotNull
    private Ubigeo ubigeo;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
}
```

### `entity/Charge.java`

```java
package pe.edu.vallegrande.ValExpress.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Entity
@Data
@Table(name = "charge")
public class Charge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 30)
    @NotBlank
    private String names;

    @Column(nullable = false, length = 50)
    @NotBlank
    private String lastnames;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Shipping_id")
    @NotNull
    private Shipping shipping;
}
```

### `repository/AddresseeRepository.java`

```java
package pe.edu.vallegrande.ValExpress.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Addressee;

public interface AddresseeRepository extends JpaRepository<Addressee, Integer> {

    // WHERE deleted_at IS NULL: solo los activos
    List<Addressee> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL: los eliminados lógicamente
    List<Addressee> findByDeletedAtIsNotNull();
}
```

### `repository/ChargeRepository.java`

```java
package pe.edu.vallegrande.ValExpress.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Charge;

public interface ChargeRepository extends JpaRepository<Charge, Integer> {
}
```

### `repository/ShippingRepository.java`

```java
package pe.edu.vallegrande.ValExpress.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import pe.edu.vallegrande.ValExpress.entity.Shipping;

public interface ShippingRepository extends JpaRepository<Shipping, Integer> {

    List<Shipping> findByCodeContaining(String code);

    List<Shipping> findByStatuContaining(String statu);

    // WHERE deleted_at IS NULL: solo los activos
    List<Shipping> findByDeletedAtIsNull();

    // WHERE deleted_at IS NOT NULL: los eliminados lógicamente
    List<Shipping> findByDeletedAtIsNotNull();
}
```

### `services/UbigeoServices.java`

```java
package pe.edu.vallegrande.ValExpress.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Ubigeo;
import pe.edu.vallegrande.ValExpress.repository.UbigeoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class UbigeoServices {

    @Autowired
    private UbigeoRepository ubigeoRepository;

    public List<Ubigeo> listarActivos() {
        return ubigeoRepository.findByDeletedAtIsNull();
    }

    public Ubigeo guardar(Ubigeo item) {
        return ubigeoRepository.save(item);
    }

    public Ubigeo actualizar(Integer id, Ubigeo item) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Ubigeo no encontrado"));
        existente.setDepartment(item.getDepartment());
        existente.setProvince(item.getProvince());
        existente.setDistrict(item.getDistrict());
        existente.setDirection(item.getDirection());
        return ubigeoRepository.save(existente);
    }

    public Ubigeo eliminar(Integer id) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Ubigeo no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return ubigeoRepository.save(existente);
    }

    public List<Ubigeo> listarEliminados() {
        return ubigeoRepository.findByDeletedAtIsNotNull();
    }

    public Ubigeo restaurar(Integer id) {
        Ubigeo existente = ubigeoRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Ubigeo no encontrado"));
        existente.setDeletedAt(null);
        return ubigeoRepository.save(existente);
    }
}
```

### `services/ShippingServices.java`

```java
package pe.edu.vallegrande.ValExpress.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Shipping;
import pe.edu.vallegrande.ValExpress.repository.ShippingRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ShippingServices {

    @Autowired
    private ShippingRepository shippingRepository;

    public List<Shipping> listarActivos() {
        return shippingRepository.findByDeletedAtIsNull();
    }

    public Shipping guardar(Shipping item) {
        return shippingRepository.save(item);
    }

    public Shipping actualizar(Integer id, Shipping item) {
        Shipping existente = shippingRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Shipping no encontrado"));
        existente.setCode(item.getCode());
        existente.setWeigh(item.getWeigh());
        existente.setStatu(item.getStatu());
        existente.setUbigeo(item.getUbigeo());
        existente.setAddresseeId(item.getAddresseeId());
        return shippingRepository.save(existente);
    }

    public Shipping eliminar(Integer id) {
        Shipping existente = shippingRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Shipping no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return shippingRepository.save(existente);
    }

    public List<Shipping> listarEliminados() {
        return shippingRepository.findByDeletedAtIsNotNull();
    }

    public Shipping restaurar(Integer id) {
        Shipping existente = shippingRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Shipping no encontrado"));
        existente.setDeletedAt(null);
        return shippingRepository.save(existente);
    }
}
```

### `services/AddresseeServices.java`

```java
package pe.edu.vallegrande.ValExpress.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Addressee;
import pe.edu.vallegrande.ValExpress.repository.AddresseeRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;

@Service
public class AddresseeServices {

    @Autowired
    private AddresseeRepository addresseeRepository;

    public List<Addressee> listarActivos() {
        return addresseeRepository.findByDeletedAtIsNull();
    }

    public Addressee guardar(Addressee item) {
        return addresseeRepository.save(item);
    }

    public Addressee actualizar(Integer id, Addressee item) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Addressee no encontrado"));
        existente.setNames(item.getNames());
        existente.setLastnames(item.getLastnames());
        existente.setNumber_cellphone(item.getNumber_cellphone());
        existente.setType_document(item.getType_document());
        existente.setNumber_document(item.getNumber_document());
        existente.setUbigeo(item.getUbigeo());
        return addresseeRepository.save(existente);
    }

    public Addressee eliminar(Integer id) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Addressee no encontrado"));
        existente.setDeletedAt(LocalDateTime.now());
        return addresseeRepository.save(existente);
    }

    public List<Addressee> listarEliminados() {
        return addresseeRepository.findByDeletedAtIsNotNull();
    }

    public Addressee restaurar(Integer id) {
        Addressee existente = addresseeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Addressee no encontrado"));
        existente.setDeletedAt(null);
        return addresseeRepository.save(existente);
    }
}
```

### `services/ChargeServices.java`

```java
package pe.edu.vallegrande.ValExpress.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pe.edu.vallegrande.ValExpress.entity.Charge;
import pe.edu.vallegrande.ValExpress.repository.ChargeRepository;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ChargeServices {

    @Autowired
    private ChargeRepository chargeRepository;

    public List<Charge> listarTodos() {
        return chargeRepository.findAll();
    }

    public Charge guardar(Charge charge) {
        return chargeRepository.save(charge);
    }

    public Charge actualizar(Integer id, Charge charge) {
        Charge existente = chargeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Charge no encontrado"));
        existente.setNames(charge.getNames());
        existente.setLastnames(charge.getLastnames());
        existente.setShipping(charge.getShipping());
        return chargeRepository.save(existente);
    }

    public Charge eliminar(Integer id) {
        Charge existente = chargeRepository.findById(id).orElseThrow(() -> new NoSuchElementException("Charge no encontrado"));
        chargeRepository.delete(existente);
        return existente;
    }
}
```

### `services/ShippingArchivoService.java`

```java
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
```

### `controller/ShippingArchivoController.java`

```java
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
```

### `controller/UbigeoController.java`

```java
package pe.edu.vallegrande.ValExpress.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.ValExpress.entity.Ubigeo;
import pe.edu.vallegrande.ValExpress.services.UbigeoServices;

import java.util.List;

@RestController
@RequestMapping("/ubigeos")
public class UbigeoController {

    @Autowired
    private UbigeoServices ubigeoServices;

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
```

### `controller/ShippingController.java`

```java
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
```

### `controller/AddresseeController.java`

```java
package pe.edu.vallegrande.ValExpress.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import pe.edu.vallegrande.ValExpress.entity.Addressee;
import pe.edu.vallegrande.ValExpress.services.AddresseeServices;

import java.util.List;

@RestController
@RequestMapping("/addressees")
public class AddresseeController {

    @Autowired
    private AddresseeServices addresseeServices;

    @GetMapping
    public List<Addressee> listarActivos() {
        return addresseeServices.listarActivos();
    }

    @PostMapping
    public Addressee crear(@Valid @RequestBody Addressee item) {
        return addresseeServices.guardar(item);
    }

    @PutMapping("/{id}")
    public Addressee actualizar(@PathVariable Integer id, @Valid @RequestBody Addressee item) {
        return addresseeServices.actualizar(id, item);
    }

    @DeleteMapping("/{id}")
    public Addressee eliminar(@PathVariable Integer id) {
        return addresseeServices.eliminar(id);
    }

    @GetMapping("/eliminados")
    public List<Addressee> listarEliminados() {
        return addresseeServices.listarEliminados();
    }

    @PutMapping("/restaurar/{id}")
    public Addressee restaurar(@PathVariable Integer id) {
        return addresseeServices.restaurar(id);
    }
}
```

### `controller/ChargeController.java`

```java
package pe.edu.vallegrande.ValExpress.controller;

import pe.edu.vallegrande.ValExpress.entity.Charge;
import pe.edu.vallegrande.ValExpress.services.ChargeServices;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController 
@RequestMapping ("/charges")
public class ChargeController {
    @Autowired 
    private ChargeServices chargeServices;

    @GetMapping 
    public List<Charge> listarTodos() {
        return chargeServices.listarTodos();
    }

    @PostMapping 
    public Charge crear(@Valid @RequestBody Charge charge) {
        return chargeServices.guardar(charge);
    }

    @PutMapping ("/{id}")
    public Charge actualizar(@PathVariable Integer id, @Valid @RequestBody Charge charge) {
        return chargeServices.actualizar(id, charge);
    }

    @DeleteMapping ("/{id}")
    public Charge eliminar(@PathVariable Integer id) {
        return chargeServices.eliminar(id);
    }
    
}
```

### `src/main/resources/application.properties`

```properties
server.port=${PORT:8080}

spring.datasource.url=${DB_URL:jdbc:sqlserver://localhost:1450;databaseName=ValExpress;encrypt=true;trustServerCertificate=true}
spring.datasource.username=${DB_USER:sa}
spring.datasource.password=${DB_PASSWORD:Admin12345}
spring.datasource.driver-class-name=${DB_DRIVER:com.microsoft.sqlserver.jdbc.SQLServerDriver}

spring.jpa.hibernate.ddl-auto=${DDL_AUTO:none}
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

Los valores por defecto son los del instituto (SQL Server en `localhost:1450`, BD `ValExpress`, `sa`). Se pueden cambiar con variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `PORT`).

## 6. Verificar

```
.\mvnw.cmd clean compile
.\mvnw.cmd spring-boot:run
```

Swagger: `http://localhost:8080/swagger-ui.html`. Endpoints: `/ubigeos`, `/shippings`, `/addressees`, `/charges`, `/api/shipping-archivo/importar/excel|csv` (campo `archivo`) y `/api/shipping-archivo/exportar/excel|pdf`.

## 7. Detalles de la BD (no son del código)

- `number_document`, `number_cellphone` y `type_document` son `char(n)`: SQL Server rellena con espacios (por ejemplo `"12345678    "`).
- `Shipping.Addressee_id` no tiene FK: la BD acepta un id de addressee que no existe.
