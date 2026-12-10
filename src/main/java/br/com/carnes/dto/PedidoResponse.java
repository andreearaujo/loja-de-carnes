package br.com.carnes.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PedidoResponse(
        Long id,
        OffsetDateTime criadoEm,
        String status,
        BigDecimal total,
        String enderecoEntrega,
        List<ItemPedidoResponse> itens) {
}
