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
