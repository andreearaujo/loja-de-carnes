package br.com.carnes.resource;

import java.util.List;

import org.eclipse.microprofile.jwt.JsonWebToken;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.jboss.logging.Logger;

import br.com.carnes.Pagamento;
import br.com.carnes.Pedido;
import br.com.carnes.Usuario;
import br.com.carnes.dto.PagamentoRequest;
import br.com.carnes.dto.PagamentoResponse;
import br.com.carnes.service.DtoMapper;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.WebApplicationException;

@Path("/pagamentos")
@RolesAllowed("cliente")
@Produces(MediaType.APPLICATION_JSON)
@Tag(name = "Pagamentos", description = "Registro e consulta de pagamentos simulados do cliente autenticado")
public class PagamentoResource {

    private static final Logger LOG = Logger.getLogger(PagamentoResource.class);

    @Inject
    JsonWebToken jwt;

    @Inject
    DtoMapper mapper;

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Transactional
    @Operation(summary = "Registrar pagamento simulado", description = "Registra um pagamento aprovado pelo total do pedido.")
    public Response registrar(PagamentoRequest request) {
        if (request == null || request.pedidoId() == null) {
            throw new BadRequestException("Identificador do pedido é obrigatório");
        }

        Usuario cliente = usuarioAtual();
        Pedido pedido = Pedido.find("id = ?1 and cliente.id = ?2", request.pedidoId(), cliente.id)
                .withLock(LockModeType.PESSIMISTIC_WRITE)
                .firstResult();
        if (pedido == null) {
            throw new NotFoundException("Pedido não encontrado");
        }
        if (Pagamento.count("pedido.id", pedido.id) > 0) {
            throw new WebApplicationException("Já existe pagamento para este pedido", Response.Status.CONFLICT);
        }

        Pagamento pagamento = new Pagamento();
        pagamento.pedido = pedido;
        pagamento.valor = pedido.total;
        pagamento.status = "APROVADO";
        pagamento.persist();

        LOG.infof("Pagamento simulado registrado (pagamento=%d, pedido=%d).", pagamento.id, pedido.id);
        return Response.status(Response.Status.CREATED).entity(mapper.pagamento(pagamento)).build();
    }

    @GET
    @Transactional
    @Operation(summary = "Listar pagamentos do cliente", description = "Retorna somente pagamentos associados aos pedidos do cliente autenticado.")
    public List<PagamentoResponse> listar() {
        return Pagamento.<Pagamento>list("pedido.cliente.id = ?1 order by criadoEm desc", usuarioAtual().id)
                .stream().map(mapper::pagamento).toList();
    }

    @GET
    @Path("/{id}")
    @Transactional
    @Operation(summary = "Consultar pagamento", description = "Consulta um pagamento pertencente ao cliente autenticado.")
    public PagamentoResponse buscarPorId(@PathParam("id") Long id) {
        Pagamento pagamento = Pagamento.find("id = ?1 and pedido.cliente.id = ?2", id, usuarioAtual().id)
                .firstResult();
        if (pagamento == null) {
            throw new NotFoundException("Pagamento não encontrado");
        }
        return mapper.pagamento(pagamento);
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
}
