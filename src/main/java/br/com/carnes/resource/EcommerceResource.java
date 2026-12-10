package br.com.carnes.resource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import jakarta.persistence.LockModeType;
import br.com.carnes.Carne;
import br.com.carnes.Endereco;
import br.com.carnes.ItemPedido;
import br.com.carnes.Lote;
import br.com.carnes.Pedido;
import br.com.carnes.Usuario;
import br.com.carnes.dto.CompraRequest;
import br.com.carnes.dto.ItemCompraRequest;
import br.com.carnes.dto.PedidoResponse;
import br.com.carnes.dto.ProdutoBuscaDto;
import br.com.carnes.dto.ProdutoDetalheDto;
import br.com.carnes.service.DtoMapper;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jboss.logging.Logger;

@Path("/loja")
@Produces(MediaType.APPLICATION_JSON)
public class EcommerceResource {

    private static final Logger LOG = Logger.getLogger(EcommerceResource.class);
    private static final int MAX_ITEMS_PER_ORDER = 50;

    @Inject
    DtoMapper mapper;

    @Inject
    JsonWebToken jwt;

    @GET
    @Path("/produtos")
    @PermitAll
    @Transactional
    public List<ProdutoBuscaDto> buscarProdutos(@QueryParam("q") String termo) {
        List<Carne> carnes;
        if (termo == null || termo.isBlank()) {
            carnes = Carne.list("status = true order by nome");
        } else {
            String busca = "%" + termo.trim().toLowerCase(java.util.Locale.ROOT) + "%";
            carnes = Carne.find(
                    "status = true and (lower(nome) like ?1 or lower(descricao) like ?1) order by nome", busca).list();
        }
        return carnes.stream().map(mapper::produtoBusca).toList();
    }

    @GET
    @Path("/produtos/{id}")
    @PermitAll
    @Transactional
    public ProdutoDetalheDto buscarProdutoPorId(@PathParam("id") Long id) {
        Carne carne = Carne.find("id = ?1 and status = true", id).firstResult();
        if (carne == null) {
            throw new NotFoundException("Produto não encontrado");
        }
        return mapper.produtoDetalhe(carne);
    }

    @GET
    @Path("/favoritos")
    @RolesAllowed("cliente")
    @Transactional
    public List<ProdutoBuscaDto> listarFavoritos() {
        return usuarioAtual().desejos.stream().map(mapper::produtoBusca).toList();
    }

    @POST
    @Path("/favoritos/{carneId}")
    @RolesAllowed("cliente")
    @Transactional
    public Response adicionarFavorito(@PathParam("carneId") Long carneId) {
        Usuario usuario = usuarioAtual();
        Carne carne = Carne.findById(carneId);
        if (carne == null || !carne.status) {
            throw new NotFoundException("Produto não encontrado");
        }
        if (!usuario.desejos.contains(carne)) {
            usuario.desejos.add(carne);
        }
        return Response.noContent().build();
    }

    @DELETE
    @Path("/favoritos/{carneId}")
    @RolesAllowed("cliente")
    @Transactional
    public Response removerFavorito(@PathParam("carneId") Long carneId) {
        Usuario usuario = usuarioAtual();
        usuario.desejos.removeIf(carne -> carne.id.equals(carneId));
        return Response.noContent().build();
    }

    @POST
    @Path("/compras")
    @RolesAllowed("cliente")
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    public Response comprar(CompraRequest request) {
        Usuario cliente = usuarioAtual();
        if (request == null || request.enderecoId() == null || request.itens() == null
                || request.itens().isEmpty() || request.itens().size() > MAX_ITEMS_PER_ORDER) {
            throw new BadRequestException("Informe endereço e de 1 a " + MAX_ITEMS_PER_ORDER + " itens");
        }
        Endereco endereco = Endereco.find("id = ?1 and cliente.id = ?2", request.enderecoId(), cliente.id).firstResult();
        if (endereco == null) {
            throw new NotFoundException("Endereço de entrega não encontrado");
        }

        Map<Long, BigDecimal> quantidades = new TreeMap<>();
        for (ItemCompraRequest item : request.itens()) {
            if (item == null || item.carneId() == null || item.quantidade() == null
                    || item.quantidade().signum() <= 0 || item.quantidade().scale() > 3) {
                throw new BadRequestException("Cada item precisa de produto e quantidade positiva (até 3 casas decimais)");
            }
            quantidades.merge(item.carneId(), item.quantidade(), BigDecimal::add);
        }

        Pedido pedido = new Pedido();
        pedido.cliente = cliente;
        pedido.total = BigDecimal.ZERO.setScale(2);
        pedido.enderecoEntrega = formatarEndereco(endereco);

        for (Map.Entry<Long, BigDecimal> entrada : quantidades.entrySet()) {
            Carne carne = Carne.findById(entrada.getKey());
            if (carne == null || !carne.status || carne.preco == null || carne.preco.signum() < 0) {
                throw new NotFoundException("Produto " + entrada.getKey() + " não está disponível");
            }
            BigDecimal quantidade = entrada.getValue();
            validarEstoque(carne, quantidade);

            ItemPedido itemPedido = new ItemPedido();
            itemPedido.pedido = pedido;
            itemPedido.carne = carne;
            itemPedido.nomeProduto = carne.nome;
            itemPedido.quantidade = quantidade;
            itemPedido.precoUnitario = carne.preco;
            pedido.itens.add(itemPedido);
            pedido.total = pedido.total.add(carne.preco.multiply(quantidade).setScale(2, RoundingMode.HALF_UP));
        }

        pedido.persist();
        for (ItemPedido item : pedido.itens) {
            consumirEstoque(item.carne, item.quantidade);
        }
        LOG.infof("Compra confirmada (pedido=%d, itens=%d); estoque atualizado.",
                pedido.id, pedido.itens.size());
        return Response.status(Response.Status.CREATED).entity(mapper.pedido(pedido)).build();
    }

    @GET
    @Path("/compras")
    @RolesAllowed("cliente")
    @Transactional
    public List<PedidoResponse> historicoCompras() {
        return Pedido.<Pedido>list("cliente.id = ?1 order by criadoEm desc", usuarioAtual().id)
                .stream().map(mapper::pedido).toList();
    }

    private void validarEstoque(Carne carne, BigDecimal solicitado) {
        BigDecimal disponivel = Lote.find(
                        "carne = ?1 and quantidade > 0 and dataValidade >= ?2", carne, LocalDate.now())
                .withLock(LockModeType.PESSIMISTIC_WRITE)
                .<Lote>list()
                .stream().map(lote -> lote.quantidade).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (disponivel.compareTo(solicitado) < 0) {
            throw new jakarta.ws.rs.WebApplicationException(
                    "Estoque insuficiente para o produto " + carne.nome, Response.Status.CONFLICT);
        }
    }

    private void consumirEstoque(Carne carne, BigDecimal solicitado) {
        List<Lote> lotes = Lote.find(
                "carne = ?1 and quantidade > 0 and dataValidade >= ?2 order by dataValidade asc",
                carne, LocalDate.now()).list();
        BigDecimal restante = solicitado;
        for (Lote lote : lotes) {
            BigDecimal retirada = lote.quantidade.min(restante);
            lote.quantidade = lote.quantidade.subtract(retirada);
            restante = restante.subtract(retirada);
            if (restante.signum() == 0) {
                return;
            }
        }
        if (restante.signum() > 0) {
            throw new jakarta.ws.rs.WebApplicationException(
                    "Estoque alterado durante a compra; tente novamente", Response.Status.CONFLICT);
        }
    }

    private Usuario usuarioAtual() {
        Usuario usuario;
        try {
            usuario = Usuario.findById(Long.valueOf(jwt.getSubject()));
        } catch (NumberFormatException | NullPointerException e) {
            throw new NotFoundException("Conta do cliente não encontrada");
        }
        if (usuario == null || !"cliente".equals(usuario.perfil)) {
            throw new NotFoundException("Conta do cliente não encontrada");
        }
        return usuario;
    }

    private String formatarEndereco(Endereco endereco) {
        List<String> partes = new ArrayList<>();
        partes.add(endereco.logradouro);
        partes.add(endereco.numero);
        partes.add(endereco.bairro);
        partes.add(endereco.cep);
        if (endereco.complemento != null && !endereco.complemento.isBlank()) {
            partes.add(endereco.complemento);
        }
        if (endereco.municipioReferencia != null) {
            partes.add(endereco.municipioReferencia.nome);
            if (endereco.municipioReferencia.estado != null) {
                partes.add(endereco.municipioReferencia.estado.sigla);
            }
        }
        return String.join(", ", partes);
    }
}
