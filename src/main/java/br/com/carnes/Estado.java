package br.com.carnes;

import jakarta.persistence.Entity;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
public class Estado extends PanacheEntity {

    public String nome;
    public String sigla;

}