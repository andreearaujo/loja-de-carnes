package br.com.carnes.dto;

public record EnderecoResponse(
        Long id,
        String logradouro,
        String numero,
        String bairro,
        String cep,
        String complemento,
        String municipio,
        String estado) {
}
