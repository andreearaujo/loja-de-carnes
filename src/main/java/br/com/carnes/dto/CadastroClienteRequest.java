package br.com.carnes.dto;

public record CadastroClienteRequest(
        String nome,
        String email,
        String senha,
        String telefone,
        EnderecoRequest endereco) {
}
