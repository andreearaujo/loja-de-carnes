package br.com.carnes.dto;

import java.util.List;

public record CompraRequest(Long enderecoId, List<ItemCompraRequest> itens) {
}
