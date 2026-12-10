package br.com.carnes.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PagamentoResponse(
        Long id,
        Long pedidoId,
        BigDecimal valor,
        String status,
        OffsetDateTime criadoEm) {
}
