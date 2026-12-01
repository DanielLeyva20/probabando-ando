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
@Table(name = "shipping")

public class Shipping {
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 50)
    private String code;

    @Column (nullable = false, length = 50)
    private int weigh;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Ubigeo_id")
    private Ubigeo ubigeo;

    @Column(nullable = false, length = 20)
    private String statu;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Addressee_id")
    private Addressee addressee;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    
}
