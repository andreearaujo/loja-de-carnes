package br.com.carnes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;

@Entity
public class Pagamento extends PanacheEntity {

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(nullable = false, unique = true)
    public Pedido pedido;

    @Column(nullable = false, precision = 12, scale = 2)
    public BigDecimal valor;

    @Column(nullable = false, length = 30)
    public String status = "APROVADO";

    @Column(nullable = false)
    public OffsetDateTime criadoEm = OffsetDateTime.now();
}
