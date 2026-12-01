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
