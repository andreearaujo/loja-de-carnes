package br.com.carnes.dto;

import java.math.BigDecimal;

public record ProdutoBuscaDto(
        Long id,
        String nome,
        String descricao,
        BigDecimal preco,
        String unidade,
        BigDecimal peso,
        String marca,
        String corte) {
}
