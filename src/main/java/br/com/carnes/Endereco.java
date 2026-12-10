package br.com.carnes;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
public class Endereco extends PanacheEntity {

    public String logradouro;
    public String numero;
    public String bairro;
    public String cep;
    public String complemento;
    public String municipio;
    public String estado;

    @ManyToOne(optional = false)
    @JoinColumn(nullable = false)
    public Municipio municipioReferencia;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "cliente_id")
    public Usuario cliente;

    @JsonIgnore
    @OneToOne(mappedBy = "endereco")
    public Fornecedor fornecedor;
}