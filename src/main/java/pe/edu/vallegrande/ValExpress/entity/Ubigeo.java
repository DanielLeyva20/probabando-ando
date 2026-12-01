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
