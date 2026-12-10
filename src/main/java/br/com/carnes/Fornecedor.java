package br.com.carnes;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.JoinColumn;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Fornecedor extends PanacheEntity {

    public String nome;
    public String cnpj;
    public String telefone;
    public String email;

    @OneToOne(optional = false)
    @JoinColumn(name = "endereco_id", nullable = false, unique = true)
    public Endereco endereco;

    @JsonIgnore
    @ManyToMany
    public List<Carne> carnes = new ArrayList<>();
}