package br.com.carnes.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProdutoDetalheDto(
        Long id,
        String nome,
        String descricao,
        BigDecimal preco,
        String unidade,
        BigDecimal peso,
        String marca,
        String corte,
        String municipio,
        List<String> categorias) {
}
