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
@Table (name = "charge")

public class Charge {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column (nullable = false, length = 30)
    private String names;

    @Column (nullable = false, length = 50)
    private String lastnames;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Shipping_id")
    private Shipping shipping;

    public Object getPrice() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getPrice'");
    }    
}
