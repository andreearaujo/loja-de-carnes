package br.com.carnes.dto;

public record EnderecoRequest(
        String logradouro,
        String numero,
        String bairro,
        String cep,
        String complemento,
        Long municipioId) {
}
