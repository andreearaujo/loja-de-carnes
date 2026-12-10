package br.com.carnes.service;

import java.util.List;

import br.com.carnes.Carne;
import br.com.carnes.Endereco;
import br.com.carnes.ItemPedido;
import br.com.carnes.Pagamento;
import br.com.carnes.Pedido;
import br.com.carnes.dto.EnderecoResponse;
import br.com.carnes.dto.ItemPedidoResponse;
import br.com.carnes.dto.PagamentoResponse;
import br.com.carnes.dto.PedidoResponse;
import br.com.carnes.dto.PerfilResponse;
import br.com.carnes.dto.ProdutoBuscaDto;
import br.com.carnes.dto.ProdutoDetalheDto;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class DtoMapper {

    public ProdutoBuscaDto produtoBusca(Carne carne) {
        return new ProdutoBuscaDto(
                carne.id, carne.nome, carne.descricao, carne.preco, carne.unidade, carne.peso,
                carne.marca == null ? null : carne.marca.nome,
                carne.corte == null ? null : carne.corte.nome);
    }

    public ProdutoDetalheDto produtoDetalhe(Carne carne) {
        return new ProdutoDetalheDto(
                carne.id, carne.nome, carne.descricao, carne.preco, carne.unidade, carne.peso,
                carne.marca == null ? null : carne.marca.nome,
                carne.corte == null ? null : carne.corte.nome,
                carne.municipio == null ? null : carne.municipio.nome,
                carne.categorias.stream().map(categoria -> categoria.nome).sorted().toList());
    }

    public EnderecoResponse endereco(Endereco endereco) {
        return new EnderecoResponse(
                endereco.id, endereco.logradouro, endereco.numero, endereco.bairro, endereco.cep,
                endereco.complemento,
                endereco.municipioReferencia == null ? null : endereco.municipioReferencia.nome,
                endereco.municipioReferencia == null || endereco.municipioReferencia.estado == null
                        ? null : endereco.municipioReferencia.estado.sigla);
    }

    public PerfilResponse perfil(br.com.carnes.Usuario usuario) {
        return new PerfilResponse(usuario.id, usuario.nome, usuario.email, usuario.telefone);
    }

    public PedidoResponse pedido(Pedido pedido) {
        List<ItemPedidoResponse> itens = pedido.itens.stream()
                .map(this::itemPedido)
                .toList();
        return new PedidoResponse(
                pedido.id, pedido.criadoEm, pedido.status, pedido.total, pedido.enderecoEntrega, itens);
    }

    public PagamentoResponse pagamento(Pagamento pagamento) {
        return new PagamentoResponse(
                pagamento.id, pagamento.pedido.id, pagamento.valor, pagamento.status, pagamento.criadoEm);
    }

    private ItemPedidoResponse itemPedido(ItemPedido item) {
        return new ItemPedidoResponse(
                item.carne.id, item.nomeProduto, item.quantidade, item.precoUnitario,
                item.precoUnitario.multiply(item.quantidade).setScale(2, java.math.RoundingMode.HALF_UP));
    }
}
