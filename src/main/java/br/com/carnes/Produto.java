package br.com.carnes;

import java.math.BigDecimal;
import jakarta.persistence.Entity;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import io.quarkus.hibernate.orm.panache.PanacheEntity;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Produto extends PanacheEntity {

    public String nome;
    public String descricao;
    public BigDecimal preco;
    public String unidade;
    public boolean status = true;

}