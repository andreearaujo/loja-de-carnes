package br.com.carnes;

import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;

@Entity
public class Usuario extends PanacheEntity {

    @Column(nullable = false, unique = true, length = 254)
    public String email;

    @Column(nullable = false, length = 120)
    public String nome;

    @Column(nullable = false)
    @JsonIgnore
    public String senhaHash;

    @Column(length = 30)
    public String telefone;

    @Column(nullable = false, length = 20)
    public String perfil = "cliente";

    @JsonIgnore
    @ManyToMany
    @JoinTable(name = "lista_desejos")
    @OrderBy("id")
    public List<Carne> desejos = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "cliente")
    public List<Endereco> enderecos = new ArrayList<>();
}
