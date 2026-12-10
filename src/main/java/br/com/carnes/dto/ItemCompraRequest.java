package br.com.carnes.dto;

import java.math.BigDecimal;

public record ItemCompraRequest(Long carneId, BigDecimal quantidade) {
}
