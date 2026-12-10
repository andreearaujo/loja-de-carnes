package br.com.carnes;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.ManyToMany;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
public class Carne extends Produto {

    public BigDecimal peso;

    @ManyToOne
    public Marca marca;

    @ManyToOne
    public Corte corte;

    @ManyToOne
    public Municipio municipio;

    @JsonIgnore
    @ManyToMany
    public List<Categoria> categorias = new ArrayList<>();

    @JsonIgnore
    @ManyToMany(mappedBy = "carnes")
    public List<Fornecedor> fornecedores = new ArrayList<>();
}