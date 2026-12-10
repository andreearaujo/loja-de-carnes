package br.com.carnes;

import java.math.BigDecimal;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class ItemPedido extends PanacheEntity {

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    public Pedido pedido;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(nullable = false)
    public Carne carne;

    @Column(nullable = false, length = 160)
    public String nomeProduto;

    @Column(nullable = false, precision = 12, scale = 3)
    public BigDecimal quantidade;

    @Column(nullable = false, precision = 12, scale = 2)
    public BigDecimal precoUnitario;
}
