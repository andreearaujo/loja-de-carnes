package br.com.carnes;

import java.math.BigDecimal;
import java.time.LocalDate;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
public class Lote extends PanacheEntity {

    public String codigo;
    public LocalDate dataValidade;
    public BigDecimal quantidade;

    @ManyToOne(optional = false)
    @JoinColumn(nullable = false)
    public Carne carne;

}