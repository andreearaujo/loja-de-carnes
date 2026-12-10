package br.com.carnes.dto;

import java.math.BigDecimal;

public record ItemPedidoResponse(
        Long carneId,
        String nomeProduto,
        BigDecimal quantidade,
        BigDecimal precoUnitario,
        BigDecimal subtotal) {
}
