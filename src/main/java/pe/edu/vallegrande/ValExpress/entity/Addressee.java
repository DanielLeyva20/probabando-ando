package pe.edu.vallegrande.ValExpress.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Data;
import tools.jackson.core.util.Separators.Spacing;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "addressee")
public class Addressee {
   @Id                                                   
    @GeneratedValue(strategy = GenerationType.IDENTITY)   
    private Integer id;

    @Column(nullable = false, length = 100)     
    private String names;

    @Column(nullable = false, length = 100)   
    private String lastnames;

    @Column(nullable = false, length = 9)                  
    private String number_cellphone;

    @Column(nullable = false, length = 3)
    private String type_document;

    @Column (nullable = false, length = 12)
    private String number_document;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Shipping_id")
    private Shipping shipping;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Ubigeo_id")
    private Ubigeo ubigeo;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

}
