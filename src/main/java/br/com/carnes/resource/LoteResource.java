package br.com.carnes.resource;

import br.com.carnes.Carne;
import br.com.carnes.Lote;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import jakarta.annotation.security.RolesAllowed;

@Path("/lotes")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class LoteResource {

    @GET
    public List<Lote> listar() {
        return Lote.listAll();
    }

    @POST
    @Transactional
    public Lote cadastrar(Lote lote) {
        if (lote == null) {
            throw new BadRequestException("Lote é obrigatório");
        }
        lote.carne = resolverCarne(lote.carne);
        lote.persist();
        return lote;
    }

    @GET
    @Path("/{id}")
    public Lote buscarPorId(@PathParam("id") Long id) {
        Lote lote = Lote.findById(id);
        if (lote == null) {
            throw new NotFoundException("Lote não encontrado");
        }
        return lote;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Lote atualizar(@PathParam("id") Long id, Lote dados) {
        if (dados == null) {
            throw new BadRequestException("Lote é obrigatório");
        }
        Lote lote = Lote.findById(id);
        if (lote == null) {
            throw new NotFoundException("Lote não encontrado");
        }
        lote.codigo = dados.codigo;
        lote.dataValidade = dados.dataValidade;
        lote.quantidade = dados.quantidade;
        lote.carne = resolverCarne(dados.carne);
        return lote;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        if (!Lote.deleteById(id)) {
            throw new NotFoundException("Lote não encontrado");
        }
    }

    private Carne resolverCarne(Carne informada) {
        if (informada == null) {
            throw new BadRequestException("Carne é obrigatória");
        }
        if (informada.id == null) {
            throw new BadRequestException("Carne deve ser informada por ID");
        }
        Carne carne = Carne.findById(informada.id);
        if (carne == null) {
            throw new NotFoundException("Carne não encontrada");
        }
        return carne;
    }
}