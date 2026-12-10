package br.com.carnes;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
public class Municipio extends PanacheEntity {

    public String nome;

    @ManyToOne(optional = false)
    @JoinColumn(nullable = false)
    public Estado estado;

}