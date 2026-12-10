package br.com.carnes.resource;

import br.com.carnes.Estado;
import br.com.carnes.Municipio;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import jakarta.annotation.security.RolesAllowed;

@Path("/estados")
@RolesAllowed("admin")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class EstadoResource {

    @GET
    public List<Estado> listar() {
        return Estado.listAll();
    }

    @POST
    @Transactional
    public Estado cadastrar(Estado estado) {
        if (estado == null) {
            throw new BadRequestException("Estado é obrigatório");
        }
        estado.persist();
        return estado;
    }

    @GET
    @Path("/{id}")
    public Estado buscarPorId(@PathParam("id") Long id) {
        Estado estado = Estado.findById(id);
        if (estado == null) {
            throw new NotFoundException("Estado não encontrado");
        }
        return estado;
    }

    @PUT
    @Path("/{id}")
    @Transactional
    public Estado atualizar(@PathParam("id") Long id, Estado dados) {
        if (dados == null) {
            throw new BadRequestException("Estado é obrigatório");
        }
        Estado estado = Estado.findById(id);
        if (estado == null) {
            throw new NotFoundException("Estado não encontrado");
        }
        estado.nome = dados.nome;
        estado.sigla = dados.sigla;
        return estado;
    }

    @DELETE
    @Path("/{id}")
    @Transactional
    public void excluir(@PathParam("id") Long id) {
        Estado estado = Estado.findById(id);
        if (estado == null) {
            throw new NotFoundException("Estado não encontrado");
        }
        if (Municipio.count("estado", estado) > 0) {
            throw new WebApplicationException("Estado possui municípios associados", Response.Status.CONFLICT);
        }
        estado.delete();
    }
}